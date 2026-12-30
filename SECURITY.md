# Security policy

Senioren Launcher runs on the phones of older people and their families. If you find a way to misuse it, please tell us
privately first, so that it can be fixed before others learn about it.

## Reporting a problem

**[Report a vulnerability](https://github.com/yhurynovich/senioren-launcher-ru/security/advisories/new)** (GitHub sign-in needed). Only
the maintainers can read it. Please don't open a public issue or pull request for it.

It helps to include:
- the version of the app, the phone and the Android version;
- what an attacker needs (a phone number, an SOS contact, the phone in their hands...) and what they can do with it;
- the steps to repeat it. Leave out real names, phone numbers, PINs and locations.

This is a small open-source project without a security team. You will get an answer as soon as possible, and credit in
the release notes if you want it.

## Which versions

Only the [newest release](https://github.com/yhurynovich/senioren-launcher-ru/releases/latest) gets security fixes. Install the app
only from there.

## What matters most

- **Remote commands** (SMS and Telegram): running one without being an SOS contact, or a protected one without the PIN.
- **Private data:** getting at the location, contacts, messages, medical information, or the Telegram session.
- **SOS and calls:** stopping or faking an alarm, or making the phone call or answer someone without the senior wanting it.
- **Updates:** making the launcher install something that isn't our release.
- **The settings lock:** getting past the PIN.

Known limits, no need to report: a command typed by hand in an SMS is not encrypted, and the sender of an SMS can be
faked, which is why commands that change something need the PIN (the Nanny app can encrypt its commands); while the two
apps connect, someone who can hold back and replace SMS could sit in between, which the code on both phones shows; and questions such as `#STATUS` and `#WAAR` work without it (the answer goes to the SOS contact, not to the
faker). Anyone holding the unlocked phone can use what is on it.

## Testing safely

Use your own phones and accounts. Don't send messages or commands to people who didn't agree to it. A real SOS alarms real
people: warn the SOS contacts first. Never call an emergency number for a test.

A problem in [Senioren Launcher Nanny](https://github.com/yhurynovich/senioren-launcher-nanny/security/advisories/new) can be reported there. If it
concerns both apps, one report is enough.
