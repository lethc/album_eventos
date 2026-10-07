const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const sdk = process.env.ANDROID_HOME || path.join(process.env.LOCALAPPDATA, 'Android', 'Sdk');
const adb = path.join(sdk, 'platform-tools', 'adb.exe');
const directory = path.resolve(__dirname, '../docs'); fs.mkdirSync(directory, { recursive: true });
for (const name of ['android-welcome.png', 'android-share.png']) {
  const bytes = execFileSync(adb, ['exec-out', 'run-as', 'com.eduardo.album_eventos', 'cat', `files/${name}`], { maxBuffer: 10 * 1024 * 1024 });
  fs.writeFileSync(path.join(directory, name), bytes);
}
