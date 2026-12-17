# 🐙 GitHub guide

Install [Git](https://git-scm.com/downloads) first.

### One-time setup

```bash
git config --global user.name "Your Name"
git config --global user.email "you@example.com"
git clone https://github.com/Master-Harsh07/turbotyper-peer.git
cd turbotyper-peer
```

### ⬇️ Pull (get the latest changes)

```bash
git pull origin main
```

### ⬆️ Push (upload your changes)

```bash
git status                      # see what changed
git add .                       # stage the changes
git commit -m "Describe change" # save them
git pull origin main            # get others' changes first
git push origin main            # upload
```

> Pushing needs write access to this repo. Without it, **Fork** the repo, push to your fork and open a **Pull Request**.

### 🛠️ Common problems

| Problem | Fix |
|---|---|
| `rejected` on push | Run `git pull origin main`, then push again |
| `divergent branches` on pull | Run `git pull --no-rebase origin main` |
| Merge conflict | Edit the marked files, then `git add .` and `git commit` |
| Website shows old version | Wait a few minutes, then press `Ctrl + Shift + R` |

[⬅ Back to README](../README.md)
