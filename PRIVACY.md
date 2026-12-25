# Krono privacy

Updated 25 December 2026.

Krono does not require a Krono account. It does not ask for coding-platform passwords or authentication tokens.

## Data on your device

Krono stores the public handles you connect, cached profile statistics, rivals, rating history, contest schedules, reminder choices, appearance preferences and practice history (solves counted from public submissions and ones you log by hand) on your device. It also keeps a temporary cache of responses from the services below. The store edition and the original GitHub edition have separate app storage.

You can remove connected profiles and rivals in the app. Clearing the app's storage or uninstalling it removes its local data. Android device backup and restore may retain or restore app data, depending on your device's backup settings.

## Network requests

Krono requests public profile information, contest schedules and daily challenges directly from Codeforces, LeetCode, CodeChef, AtCoder and the AtCoder Problems community API at kenkoooo.com. Profile requests, including those for recent submissions used to count your solves, include the handle being looked up. Profile photos are loaded from the image addresses those platforms provide. Those services receive normal connection information, including your IP address, and apply their own privacy policies.

Opening an external profile or contest opens the corresponding website. Adding a contest to your calendar uses Android's calendar application and asks you to save the event there.

Contest schedules sync in the background. Profiles also refresh in the background if a profile card widget is on your home screen.

Krono does not operate a backend for these requests. The app has no advertising or analytics SDK. Debug builds can write basic HTTP request information to local Android logs; release builds disable HTTP logging.

## Widgets and sharing

Home screen widgets show ratings, handles and upcoming contests to anyone who can see your screen.

When you share a card, Krono saves a picture of it in its cache and gives the app you choose permission to read it. The picture includes the handles and ratings shown on the card. Nothing is shared unless you start it. Older pictures are cleared when you next share one.

## Permissions

- Internet and network state: refresh public platform data.
- Notifications: show contest reminders when permitted.
- Exact alarms: request precise reminder timing where Android permits it.
- Boot completed, wake lock and vibration: restore scheduled work and deliver reminders.

## Contact

Report privacy questions or bugs at https://github.com/MeetThakur/Krono/issues. Issues are public; do not include passwords or private account information.
