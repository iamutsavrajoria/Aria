# Contributing to Aria

Thanks for helping make Aria better. This guide explains how to report problems, suggest ideas and send code.

## Reporting bugs

1. Search the [existing issues](https://github.com/iamutsavrajoria/Aria/issues) first.
2. Open a new issue with the **Bug Report** template.
3. Include:
   - The Aria version (Settings → About)
   - Your device and Android version
   - Steps to reproduce
   - A crash log if you have one

## Suggesting features

Open an issue with the **Feature Request** template. Describe the problem you want solved, not only the solution you have in mind.

## Sending code

1. Fork the repository and create a branch from `main`.
2. Make your change. Keep each pull request focused on one thing.
3. Format the code with `./gradlew spotlessApply` and check that the project builds:
   ```bash
   ./gradlew assembleUniversalFossDebug
   ```
4. Test the change on a real device or an emulator.
5. Open a pull request using the template. Include screenshots or a screen recording for UI changes.

### Code style

- Kotlin and Jetpack Compose with Material 3.
- Follow the patterns already used in the area you are changing.
- Avoid adding new dependencies unless they are clearly needed.

### Porting code from other projects

Aria is GPL-3.0. You may only bring in code under a compatible license. Keep its license headers, and add the project to [CREDITS.md](CREDITS.md) in the same pull request.

## License

By contributing, you agree that your contributions are licensed under the [GNU General Public License v3.0](LICENSE).
