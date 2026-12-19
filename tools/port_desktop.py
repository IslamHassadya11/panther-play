#!/usr/bin/env python3
"""Copies the PC game (model, view and controller) into the Android app, unchanged except for what Android needs.

Usage:  python3 tools/port_desktop.py <path of SE-Ludo-Panther/Iteration3>

The PC code is the only source of the screens: the app runs it on top of the classes in
android/app/src/main/java/{awt,swing,sound,imageio,accessibility,nethttp}, which stand in for Java's desktop
classes on Android. The only changes made while copying:
  - the imports of java.awt, javax.swing, javax.sound.sampled, javax.imageio, javax.accessibility and
    java.net.http point to those classes;
  - Java library calls Android does not have are written with ones it has (listed in PATCHES);
  - the room server (a program of its own, not part of the game on a phone) is left out.
"""
import os
import re
import shutil
import sys

DESKTOP = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else None
APP = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'android', 'app', 'src', 'main')
JAVA = os.path.join(APP, 'java')
RESOURCES = os.path.join(APP, 'resources')
ASSETS = os.path.join(APP, 'assets')

PACKAGES = ['model', 'view', 'controller']
LEFT_OUT = {'controller/RoomServerController.java'}

RENAMES = [
    ('java.awt.', 'awt.'),
    ('javax.swing.', 'swing.'),
    ('javax.sound.sampled.', 'sound.'),
    ('javax.imageio.', 'imageio.'),
    ('javax.accessibility.', 'accessibility.'),
    ('java.net.http.', 'nethttp.'),
]

# (file, old, new): Java library calls of the PC that Android does not have.
PATCHES = [
    ('*', 'import java.util.random.RandomGenerator;\n', ''),
    ('model/Board.java', 'Collections.shuffle(shuffled, rng);', 'RandomGenerator.shuffle(shuffled, rng);'),
    ('model/Board.java', 'Collections.shuffle(questions, rng);', 'RandomGenerator.shuffle(questions, rng);'),
    ('model/Question.java', 'Collections.shuffle(shuffled, rng);', 'RandomGenerator.shuffle(shuffled, rng);'),
    ('model/CsvQuestionFile.java', 'Files.writeString(temporary, out, StandardCharsets.UTF_8);',
     'Files.write(temporary, (out).getBytes(StandardCharsets.UTF_8));'),
    ('model/FileProtection.java', 'Files.readString(keyFile, StandardCharsets.US_ASCII).strip();',
     'new String(Files.readAllBytes(keyFile), StandardCharsets.US_ASCII).strip();'),
    ('model/Lookahead.java', '        long[] seeds = random.longs(MATCHES).toArray();\n',
     '        long[] seeds = new long[MATCHES];\n        for (int i = 0; i < seeds.length; i++) {\n'
     '            seeds[i] = random.nextLong();\n        }\n'),
    ('model/QuestionBank.java', '        this.bankFiles = new QuestionFileCreator.Database(dataDirectory.resolve(KEY_FILE));',
     '        // On a phone the bank is kept in the encrypted question file, as Android has no Derby database.\n'
     '        this.bankFiles = new QuestionFileCreator.Encrypted(dataDirectory.resolve(KEY_FILE));'),
    ('model/QuestionBank.java', '        return DatabaseQuestionFile.exists(bankFile);', '        return Files.exists(bankFile);'),
    # The game's folder on a phone is the app's own folder (set by the app when it starts).
    ('model/Settings.java', '    public static Path programDirectory() {\n',
     '    public static Path programDirectory() {\n'
     '        if (System.getProperty("pantherludo.home") != null) {\n'
     '            return Path.of(System.getProperty("pantherludo.home"));\n'
     '        }\n'),
    # Android's SecureRandom is not a RandomGenerator: the game takes its numbers from it through the model's copy.
    ('controller/TutorialController.java', '        SecureRandom rng = new SecureRandom();',
     '        RandomGenerator rng = RandomGenerator.of(new SecureRandom());'),
    ('controller/OnlinePlayController.java', 'private final RandomGenerator rng = new SecureRandom();',
     'private final RandomGenerator rng = RandomGenerator.of(new SecureRandom());'),
    ('controller/SetupController.java', '        RandomGenerator rng = new SecureRandom();',
     '        RandomGenerator rng = RandomGenerator.of(new SecureRandom());'),
    ('controller/GameController.java', 'private final RandomGenerator rng = new java.security.SecureRandom();',
     'private final RandomGenerator rng = RandomGenerator.of(new java.security.SecureRandom());'),
    # The room server is not part of the phone app: its waiting time (RoomServerController.POLL_WAIT_MILLIS).
    ('controller/RoomClientController.java', 'Duration.ofMillis(RoomServerController.POLL_WAIT_MILLIS + 12_000)',
     'Duration.ofMillis(20_000 + 12_000)'),
    # Android has no Redirect.DISCARD (only the computer's voice helpers use it).
    ('view/Speech.java', 'HELPER).redirectError(ProcessBuilder.Redirect.DISCARD).start();',
     'HELPER).redirectError(ProcessBuilder.Redirect.to(new java.io.File("/dev/null"))).start();'),
    ('view/Speech.java', 'new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();',
     'new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.to(new java.io.File("/dev/null"))).start();'),
    # Read aloud on a phone uses the phone's own voice.
    ('view/Speech.java', '    private static Voice systemVoice() {\n',
     '    private static Voice systemVoice() {\n'
     '        if (PhoneVoice.ON_PHONE) {\n'
     '            return new PhoneVoice();\n'
     '        }\n'),
]

# Files that import java.util.random.RandomGenerator outside the model use the model's copy of it.
RANDOM_USERS = ['controller/GameController.java', 'controller/OnlinePlayController.java',
                'controller/SetupController.java', 'controller/TutorialController.java']


def port_source(rel, text):
    for old, new in RENAMES:
        text = text.replace(old, new)
    for file, old, new in PATCHES:
        if file == '*' or file == rel:
            if file != '*' and old not in text:
                raise SystemExit('The PC code changed, this patch no longer fits: ' + rel + ': ' + old[:60])
            text = text.replace(old, new)
    if rel in RANDOM_USERS and 'RandomGenerator' in text and 'import model.RandomGenerator;' not in text:
        text = re.sub(r'^(package [a-z.]+;\n)', r'\1\nimport model.RandomGenerator;\n', text, count=1, flags=re.M)
    return text


def main():
    if not DESKTOP or not os.path.isdir(os.path.join(DESKTOP, 'src')):
        raise SystemExit(__doc__)
    src = os.path.join(DESKTOP, 'src')
    kept = {'model/RandomGenerator.java', 'view/PhoneVoice.java'}
    for package in PACKAGES:
        target = os.path.join(JAVA, package)
        # The copy replaces the package, apart from the app's own files listed in kept.
        if os.path.isdir(target):
            for name in os.listdir(target):
                if package + '/' + name not in kept and name.endswith('.java'):
                    os.remove(os.path.join(target, name))
        os.makedirs(target, exist_ok=True)
        for root, _, files in os.walk(os.path.join(src, package)):
            for name in files:
                full = os.path.join(root, name)
                rel = os.path.relpath(full, src).replace(os.sep, '/')
                if rel in LEFT_OUT:
                    continue
                if name.endswith('.java'):
                    with open(full, encoding='utf-8') as f:
                        text = port_source(rel, f.read())
                    out = os.path.join(JAVA, rel)
                    os.makedirs(os.path.dirname(out), exist_ok=True)
                    with open(out, 'w', encoding='utf-8') as f:
                        f.write(text)
                else:
                    # Pictures, fonts, texts and the starting questions are read as class resources, as on the PC.
                    out = os.path.join(RESOURCES, rel)
                    os.makedirs(os.path.dirname(out), exist_ok=True)
                    shutil.copyfile(full, out)
    # The songs, as in the music folder next to the PC game.
    music = os.path.join(ASSETS, 'music')
    shutil.rmtree(music, ignore_errors=True)
    shutil.copytree(os.path.join(DESKTOP, 'music'), music)
    print('ported from', DESKTOP)


if __name__ == '__main__':
    main()
