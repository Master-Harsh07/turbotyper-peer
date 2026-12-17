<p align="center"><img src="docs/images/banner.svg" alt="Turbo Typer" width="100%"></p>

<p align="center"><a href="https://master-harsh07.github.io/turbotyper-peer/"><img src="docs/images/play-now.svg" alt="Play now" width="260"></a></p>

<p align="center">
  <img src="docs/images/html.svg" alt="HTML5">
  <img src="docs/images/css.svg" alt="CSS3">
  <img src="docs/images/js.svg" alt="JavaScript">
  <img src="docs/images/peerjs.svg" alt="PeerJS">
</p>

## 🏁 About the game

Turbo Typer is a typing race where your keyboard is the accelerator. Type the passage correctly to drive your car. A wrong key stalls your engine, and more misses stall it for longer.

## ✨ Features

| | Feature | Details |
|---|---|---|
| 🤖 | Race the computer | Four computer drivers |
| 👥 | Race friends | Create a room and share the 4-character code or invite link |
| ⏱️ | Race length | 30 seconds, 1, 5 or 10 minutes |
| 🎚️ | Difficulty | Easy (~30 WPM), Medium (~45 WPM), Hard (~65 WPM) |
| 📊 | Live stats | Speed, accuracy, mistakes, time left, position |
| 💥 | Engine stall | A wrong key stalls your car |

---

## 🎮 How to play

1. Open the [game](https://master-harsh07.github.io/turbotyper-peer/).
2. Enter a driver name (use a nickname).
3. Pick **Start race**, **Create room** or **Join room**.
4. Type the passage accurately to win.

## 🌐 Multiplayer

1. Click **Create room**.
2. Send the 4-character code or invite link to your friends.
3. They enter the code and click **Join room**.
4. The host picks the race length and starts.

Rooms are private and have no chat.

<details>
<summary><b>Run your own multiplayer server (optional)</b></summary>

### Option A: Deploy free on Render (works for friends anywhere)

1. On [render.com](https://render.com), choose **New → Web Service** and pick this repo.
2. Set:
   - **Root Directory:** `server`
   - **Build Command:** `npm install`
   - **Start Command:** `npm start`
3. When live you get a URL such as `https://turbotyper-peer.onrender.com`.
4. In `WebsiteCode/script.js`, find `PEER_SERVER` and use your own Render hostname:

```js
const PEER_SERVER = {host:"turbotyper-peer.onrender.com", port:443, secure:true, path:"/"};
```

5. Commit and push.

> Free Render services sleep when idle. The first **Create room** can take about 50 seconds. Click again if it times out.

### Option B: Test on your PC or the same Wi-Fi

1. Install [Node.js](https://nodejs.org) and start the server:

```bash
cd server
npm install
npm start
```

2. In `WebsiteCode/script.js` set:

```js
const PEER_SERVER = {host:"localhost", port:9000, secure:false, path:"/"};
```

3. Open a second terminal in the main project folder and serve the game:

```bash
npx serve -l 8080
```

4. Open `http://localhost:8080`.

For other devices on your Wi-Fi, replace `localhost` in step 2 with your PC's IP address, and open `http://YOUR-IP:8080` (use `http`, not `https`).

> Don't push the local setting to GitHub, or online multiplayer will stop working on the live site.

</details>

## 📚 More

- [GitHub guide: pull and push](docs/GIT_GUIDE.md)
- [Project structure](docs/PROJECT_STRUCTURE.md)

## 🤖 AI disclosure
 
The README  and the artwork  were made with the help of Claude, an AI assistant from Anthropic, and then reviewed by the author.

---

<p align="center">Made with ❤️ by <a href="https://github.com/Master-Harsh07">Master-Harsh07</a></p>
