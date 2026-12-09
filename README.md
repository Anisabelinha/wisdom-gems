# Wisdom Gems

Quotes, sayings and wisdom on elegant index cards: browse, daily pop-ups, printing on 3×5 / 4×6 / 5×8 index cards, sharing, and local Wi-Fi sync between the phone app and the computer.

* **Computer (Mac / PC):** open `www/index.html` (also delivered as *Wisdom Gems.html*) in any browser.
* **Desktop app (Mac / PC):** a small floating card window appears over other programs at gem time; it waits quietly in the menu bar / system tray and can start with the computer. Built automatically into a `.dmg` (Mac) and `.exe` (Windows).
* **Android phone:** built automatically into **Wisdom-Gems.apk**.

New builds appear under *Releases*. See **HOW-TO-BUILD-ON-GITHUB.md** for the step-by-step guide.

## Wi-Fi sync
1. Phone and computer on the same Wi-Fi.
2. Phone app › Settings › **Start Wi-Fi sync** – it shows an address and a 4-digit code.
3. Computer › Settings › type the address and code, then choose **Synchronize**, **Computer overwrites phone** or **Phone overwrites computer**.

Data goes directly between the two devices on the local network (port 8765) and only while the phone shows the sync screen. Each side keeps a copy from just before the sync (“Undo last sync”).

## Notes
* `android/app/wisdomgems-release.keystore` signs the app. Keep it: updates must be signed with the same key, otherwise Android asks to uninstall first (which would erase the phone's quotes).
