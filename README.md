# ShowMe

> [!WARNING]
> **This is a vibe coded project.** Feel free to copy anything you want: it's MIT licensed. If you'd like, point your clanker at this repo and let it start building on it. `AGENTS.md` is already here to brief it.

A hobby project, born out of frustration. On Android, you hit share and the app decides what you can do with your own stuff: you can't copy it, you can't see what's actually being sent, and it doesn't go where you want it to. So ShowMe sits in the middle.

- Share anything to ShowMe, or open anything with it, and it shows exactly what arrived: the type, the link, the text, the file name and size, every hidden extra.
- **Send it on** passes the share to the app you actually wanted.
- **Copy** gets you the raw details.
- **Save** keeps a share for good, and **History** logs the last few automatically (10 by default, changeable in settings).

<p align="center">
  <img src="docs/share.png" width="240" alt="An incoming share: action, MIME type, flags and extras in cards, with Save, Copy and Send it on buttons">
  <img src="docs/history.png" width="240" alt="History screen: keep-last setting, saved shares and recent shares">
  <img src="docs/detail.png" width="240" alt="A saved record with Save, Copy and Send again buttons and the full report">
</p>

No Gradle, no Android Studio, no libraries. Build steps are in `AGENTS.md`.

## License

MIT, see `LICENSE`.
