# Wisdom Gems: building the apps on GitHub (step by step)

This folder contains everything needed. GitHub builds the apps for you, for free.
You will get:

* **Wisdom-Gems.apk** for Android phones (including Fairphone)
* **Wisdom-Gems-mac-universal.dmg** for Mac
* **Wisdom-Gems-win-x64.exe** for Windows PC

---

## 1. Create an empty repository

1. Go to **github.com** and sign in.
2. Click **+** (top right) › **New repository**.
3. Name it `wisdom-gems`, choose **Private**, and do **not** tick "Add a README".
4. Click **Create repository**.

## 2. Upload the files

1. On the new, empty repository page, click the link **uploading an existing file**.
2. Unzip `Wisdom-Gems-app-project.zip` on your computer and open the folder `wisdom-gems` inside it.
3. **Mac only:** press **Cmd + Shift + .** (full stop) in Finder to show the hidden items. You must now also see `.github` and `.gitignore`.
4. Select **everything inside** the `wisdom-gems` folder (Cmd + A, or Ctrl + A on Windows). Select its contents, not the folder itself.
5. Drag the selection into the GitHub page and wait until all files are listed.
6. Click **Commit changes** at the bottom.

**Check:** the repository's main page should now show the folders `.github`, `android`, `desktop` and `www`, plus a few files.

> If `.github` is missing, the hidden folder was not uploaded. Click **Add file › Create new file**, type the name
> `.github/workflows/build-android.yml`, paste in the contents of that file from the zip (open it with TextEdit or Notepad),
> and click **Commit changes**. Do the same for `.github/workflows/build-desktop.yml`.

## 2b. Add the signing key as two secrets (once)

The Android app is signed with a private key that must **not** be uploaded with the files.
Open *Wisdom-Gems-signing-key.txt* (Claude gave it to you separately). Then, in the repository:

1. Click **Settings** (top of the repository) › **Secrets and variables** › **Actions**.
2. Click **New repository secret**. Name: `WG_KEYSTORE_B64`. Secret: paste the long text from the file. Click **Add secret**.
3. Click **New repository secret** again. Name: `WG_KEYSTORE_PASSWORD`. Secret: paste the password from the file. Click **Add secret**.

## 3. Let GitHub build the apps

1. Click the **Actions** tab. Two builds start automatically: Android, and Mac + PC.
2. Wait about 10–20 minutes, until both show a **green check mark** ✓.
   If you added the secrets after the Android build had already run, open **Actions › Build Wisdom Gems Android app › Run workflow** to build it again.
   If one shows a red ✗, open it, copy the error text, and send it to Claude.

## 4. Download and install

On the repository's main page, click **Releases** (on the right side).

### Android phone
* On the phone, sign in to github.com, open **Releases** and download **Wisdom-Gems.apk** (in the "Wisdom Gems for Android" release).
* Open the downloaded file. If the phone asks, allow your browser or Files app to **install unknown apps**.
* For updates, install the new APK over the old one. Your quotes stay on the phone.

### Mac
* Download the **.dmg**, open it, and drag **Wisdom Gems** into **Applications**.
* The first time you open it, macOS says it cannot check the app. Go to **System Settings › Privacy & Security**, scroll down and click **Open Anyway**.
* If macOS says the app is "damaged", open **Terminal** and paste this line, then press Enter:
  `xattr -cr "/Applications/Wisdom Gems.app"`

### Windows PC
* Download the **.exe** and run it.
* If Windows shows "Windows protected your PC", click **More info › Run anyway**.

## 5. Move your quotes into the desktop app

The desktop app keeps its own collection. To bring in the quotes you already have:

1. In the browser version (*Wisdom Gems.html*), open **Settings** and click **Download backup**.
2. In the desktop app, open **Settings** and click **Merge a sync file…**, then choose that backup.

From then on, use **Wi-Fi sync** between the desktop app and the phone.

## 6. Updating later

When Claude gives you new files, upload them the same way (**Add file › Upload files**). Files with the same name are replaced.
The builds run again by themselves, and new downloads appear under **Releases**.

**Important:** keep the file *Wisdom-Gems-signing-key.txt* safe and private, and never delete the two repository secrets.
Phone updates must be signed with that key. Without it, the phone app would have to be uninstalled first, which deletes its quotes.

---

## Notes

* **Private repository:** downloading from **Releases** requires being signed in to GitHub, including on the phone.
* **Free build time:** GitHub's free plan includes 2,000 build minutes a month for private repositories. One full Mac + PC + Android build uses roughly 100 of them, because Mac minutes count ten times.
* **iPhone:** not included for now. It can be added later using a Mac with Xcode.
