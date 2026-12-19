# FTC Messenger

FTC Messenger is an Android messaging app built with Kotlin, Firebase Authentication, Cloud Firestore, and Firebase Storage.

## Current features

- Email and password registration and sign-in
- User profile and automatically generated FTC ID
- Search users by FTC ID
- Send, accept, and reject friend requests
- Direct chats and group chats
- Real-time text messaging
- Reply to messages, reactions, message deletion, and read receipts
- Send compressed photos in chats
- Send and play short voice messages stored as Base64 in Firestore (up to 50 seconds / 450 KB)
- Video upload requires Firebase Storage; when Storage is unavailable, the app explains that video sending is unavailable
- Stories with photo previews and 24-hour expiry
- Messenger-inspired dark interface and FTC launcher icon

Some features still need testing on physical Android devices. This project is not yet a full replacement for Facebook Messenger; for example, push notifications and video calls are not included. Voice messages are available, but need testing on physical devices.

## Firebase setup

The app uses the Firebase project configured in `app/google-services.json`.

Before testing with your own Firebase project:

1. Create an Android app in Firebase with package name `com.ftcmessenger.app`.
2. Enable **Email/Password** under Authentication > Sign-in method.
3. Create a Cloud Firestore database.
4. Publish the repository's `firestore.rules` in Firebase Console > Firestore Database > Rules. This includes the bounded Base64 voice-message field.
5. Firebase Storage is optional for text, photos, stories, and the new short voice-message path. Enable and publish `storage.rules` only if you want video uploads or legacy Storage media.
6. Make sure the Firebase Android configuration file is located at `app/google-services.json`.

**Important:** Committing rules to GitHub does not publish them to Firebase. They must be copied/published in the Firebase Console (or deployed with the Firebase CLI).

### Optional: deploy Firebase rules from GitHub Actions

The repository includes a manual workflow named **Deploy Firebase Rules**. To authorize it:

1. In Google Cloud Console for project `ftc-messenger`, create a dedicated service account with only the permissions required to deploy Firebase Security Rules.
2. Create a JSON key for that service account and add the complete JSON as a GitHub repository Actions secret named `FIREBASE_SERVICE_ACCOUNT` (Repository Settings > Secrets and variables > Actions).
3. Never commit the JSON key or send it in chat. Keep it private and rotate/revoke it if it is exposed.
4. In GitHub Actions, run **Deploy Firebase Rules** manually.

This workflow deploys only the repository's Firestore and Storage rules. It does not enable Authentication providers, create a Firestore database, or enable the Storage bucket; those are one-time Firebase Console setup tasks.


## Build an APK with GitHub Actions

1. Open the repository's **Actions** tab.
2. Select **Build FTC Messenger APK**.
3. Open the latest successful workflow run.
4. Scroll to **Artifacts** and download `FTC-Messenger-APK`.
5. Extract the downloaded ZIP and install the APK on an Android device.

The workflow produces a debug APK for testing. A debug APK is not a Play Store release build.

## Testing checklist

- Register a test account and sign in.
- Search for another test account using its FTC ID and send a friend request.
- Accept the request from the other account.
- Send text and photo messages in a direct chat.
- Confirm video sending shows the Storage-required notice when Storage is not enabled.
- Create a group chat and test messaging.
- Upload a story and confirm it expires after 24 hours.

Test with accounts and media that you are allowed to use. Do not publish private credentials or Firebase service-account keys in this repository.
