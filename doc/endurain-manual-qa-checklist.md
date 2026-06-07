# Endurain Manual QA Checklist

Use a local or test Endurain instance and an API key with `activities:upload` scope. Do not store real production API keys in notes, screenshots, or logs.

## Setup

- Install a debug build on an emulator or device.
- Configure `Settings -> Integrations -> Endurain` with the Endurain base URL and test API key.
- Keep one recorded GPS workout available in FitoTrack.
- Keep at least one older finished GPS workout that has not been uploaded to Endurain.

## Configured Manual Upload

- Open a finished GPS workout.
- Use the overflow menu and tap `Upload to Endurain`.
- Expected app result: a queued confirmation is shown and the Endurain status changes to `Pending` or `Uploading`.
- Expected queue summary: pending count increases, then uploaded count increases after the worker succeeds.
- Expected Endurain result: one new activity appears with matching route data.
- Expected workout detail state: Endurain status eventually changes to `Uploaded`, or `Failed` with a safe error message.

## Manual Reupload Confirmation

- Use a workout whose Endurain status is already `Uploaded`.
- Open the workout detail overflow menu and tap `Upload to Endurain`.
- Expected app result: a confirmation dialog appears before upload starts.
- Expected dialog text: it warns that the workout is already marked as uploaded and another upload may create a duplicate activity.
- Tap `Cancel`.
- Expected app result: no upload starts and no new Endurain activity is created.
- Tap `Upload to Endurain` again, then confirm `Upload again`.
- Expected app result: a queued confirmation is shown, then the queue status moves through `Pending` or `Uploading`.
- Expected queue behavior: the existing queue row is reused; no second local queue row is created.
- Expected Endurain result: a duplicate activity may be created, confirming that the user explicitly accepted the risk.

## Auto Upload After Recording

- Enable Endurain uploads and automatic upload.
- Record and save a new GPS workout.
- Expected app result: the workout detail eventually shows `Pending`, `Uploading`, or `Uploaded`.
- Expected Endurain result: the activity appears without manually exporting a GPX file.
- Expected queue summary: pending count increases first, then uploaded count increases after completion.

## Offline Upload And Retry

- Enable automatic upload.
- Disconnect the device from all networks.
- Record and save a GPS workout.
- Expected app result: the workout is queued and remains pending or retryable.
- Reconnect the network.
- Expected app result: WorkManager retries and the status becomes `Uploaded`.
- Expected Endurain result: one matching activity appears.

## Wrong API Key Or Missing Scope

- Save an invalid API key, or a key without `activities:upload` scope.
- Queue a workout with auto upload, backfill, or retry.
- Expected app result: status becomes `Failed`.
- Expected error text: authentication/API key/scope guidance is shown.
- Expected logs: no full API key is present.
- Restore a valid API key and use retry.
- Expected result: failed rows move back to pending and upload succeeds.

## Wrong Base URL

- Save a URL that points to a server without Endurain's upload endpoint.
- Queue a workout.
- Expected app result: status eventually shows a URL/upload endpoint failure for HTTP 404, or a network failure if the server cannot be reached.
- Restore the correct URL and retry.

## Backfill Old Workouts

- Open Endurain settings.
- Tap `Queue all old workouts`.
- Expected app result: the message reports the number of newly queued finished workouts.
- Expected queue summary: pending count increases by that number.
- Expected skipped data: finished workouts without GPS route samples are not queued.
- Tap `Queue all old workouts` again.
- Expected app result: the message reports zero newly queued workouts.
- Expected Endurain result: old activities upload once, without duplicate queue rows.

## Retry Failed Bulk Action

- Create at least one failed upload using a wrong key or URL.
- Restore valid settings.
- Open Endurain settings and tap `Retry failed uploads`.
- Expected app result: failed count drops and pending count increases.
- Expected Endurain result: retried activities appear after background upload.

## Interrupted Upload Recovery

- Queue a GPS workout and interrupt the app/process or emulator while the status is `Uploading`.
- Reopen the app after enough time has passed for stale upload recovery.
- Expected app result: the stuck upload returns to the queue and is retried instead of remaining `Uploading` forever.

## Wi-Fi Only

- Enable `Upload over Wi-Fi only`.
- Queue a workout while the device is on a metered/mobile network.
- Expected app result: the queue row remains pending until an unmetered network is available.
- Connect Wi-Fi.
- Expected result: upload work runs and the status becomes `Uploaded`.
- Disable `Upload over Wi-Fi only`.
- Queue another workout on any connected network.
- Expected result: WorkManager can run with a connected network.

## Cleanup

- Delete test activities from Endurain.
- Use retry/backfill only with test data after cleanup to avoid accidental duplicate activities.
- If necessary, clear FitoTrack app data on the emulator/device to remove the local queue and saved test API key.
