# Galaxy S21+ setup

1. Build and sideload the debug or signed release APK.
2. In Android Settings, grant PA notification access.
3. Grant usage access if usage summaries are desired.
4. In PA Settings, choose immediate or delayed application locking.
5. On a rooted device, approve the one-time `su` request. Root functions remain
   unavailable when approval is denied; the rest of the app continues normally.
6. Exempt PA from Samsung battery optimization if scheduled daily briefings or
   continuous notification capture are important.

## Existing-message indexing

- Open **Unified inbox** and choose **Import SMS history** to request a one-time,
  read-only import of up to the latest 2,000 received text messages. Imported
  content is deduplicated and stored only in PA's encrypted database.
- Android classifies `READ_SMS` as installer-restricted. Samsung may refuse the
  permission for a sideloaded app; if so, PA continues to capture notifications
  without the historical SMS import.
- When notification access connects, PA immediately indexes supported alerts
  still visible in the notification tray, then captures future alerts.
- WhatsApp and email do not expose supported APIs for reading their private
  history. PA indexes their visible and future notifications, but does not copy
  or bypass those apps' sandboxed databases.
- Grant **Contacts** in PA Settings to replace mobile-money phone numbers with
  matching names from the device address book. PA does not upload contacts.

Root automation cannot root a device and does not bypass Android or Samsung
security controls. The user is responsible for the device's root solution and
its allow-list.
