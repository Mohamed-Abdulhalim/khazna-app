<div align="center">

<img src="docs/icon.svg" width="120" alt="Khazna app icon, an engraved rosette" />

# Khazna

**Five money cards a day. Then it closes.**

An offline Android app that replaces a bit of my scrolling with the best ideas I can find about money.

[![Build APK](https://github.com/Mohamed-Abdulhalim/khazna-app/actions/workflows/android.yml/badge.svg)](https://github.com/Mohamed-Abdulhalim/khazna-app/actions/workflows/android.yml)

[**Download the APK**](https://github.com/Mohamed-Abdulhalim/khazna-app/releases/latest/download/khazna.apk)

<img src="docs/screens.png" width="900" alt="Four Khazna screens: a true story card, a choice card, the advice sheet and a returning question" />

</div>

---

## Why I built this

I wanted something on my phone that was more interesting than a feed, and I like reading about money and how people think about it. The trouble is that most money books share the same few ideas, and most advice apps are quote machines.

So I built the version I'd open every day. Khazna means vault, or safe, in Arabic.

## What makes a card

Every card has to carry four things, or it doesn't go in:

| | |
|---|---|
| **A claim with a number** | "You can save perfectly and still lose over a third overnight" |
| **The move** | Something specific to do about it |
| **When this advice is wrong** | The part most money books skip |
| **How solid it is** | Documented, research, plain arithmetic, or just judgement |

There are five kinds: true stories, principles, traps, places where the greats disagree, and calls where you choose before you see the reasoning.

## How it works

- **It ends.** You get 5 cards a day (or 10, or 15). After the last one, the vault closes until tomorrow.
- **It asks you back.** Save a card and it returns as a question after 3 days, then 7, 21 and 60. Forget it and it's back tomorrow.
- **It's offline.** Cards and progress live on the phone. No account, no tracking, no notifications.
- **It updates when I say so.** One button checks this repo for a newer card pack. A pack that fails validation is refused and the old one stays.
- **The art is code.** Each card gets its own engraved rosette, drawn like the patterns on banknotes. It turns slowly and shifts as you tilt the phone. On some cards the bright part of the pattern shows the number, like the 62% that was left.

## Install it

1. On your Android phone, open [khazna.apk](https://github.com/Mohamed-Abdulhalim/khazna-app/releases/latest/download/khazna.apk)
2. If Android asks, allow your browser to install unknown apps
3. Tap **Install**

New versions install over the old one and keep your progress. It needs Android 8 or newer.

## Adding cards

All the content is in [`content/cards.json`](content/cards.json). Add cards at the end, raise `version` by one, and merge. Anyone with the app gets them by tapping **Vault, Update cards**, with no reinstall.

The tests check that every card is complete, fits the screen, and doesn't sit next to another of its kind.

## Built with

| | |
|---|---|
| **App** | Kotlin and Jetpack Compose |
| **Storage** | A JSON file and SharedPreferences |
| **Type** | Bodoni Moda and Hanken Grotesk, both under the [Open Font License](licenses) |
| **Tests** | JUnit and Robolectric, including a run through a whole day of the app |
| **Builds** | GitHub Actions tests every pull request and publishes the APK from `main` |

## Run it yourself

```bash
git clone https://github.com/Mohamed-Abdulhalim/khazna-app.git
cd khazna-app
./gradlew assembleDebug
```

You need Java 17 or newer and the Android SDK. The key in `signing/` is public on purpose, so every build can install over the last one. Use your own if you publish a fork.

---

<div align="center">

Made in Cairo by **Mohamed Abdelhalim** · [halim.pro](https://halim.pro)

<sub>MIT licensed. The ideas belong to the people credited on each card.</sub>

</div>
