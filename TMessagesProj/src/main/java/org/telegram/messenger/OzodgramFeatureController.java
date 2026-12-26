package org.telegram.messenger;

import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Locale;

public class OzodgramFeatureController {
    public static final int EVENT_SNAPSHOT = 0;
    public static final int EVENT_DELETED = 1;
    public static final int EVENT_EDITED = 2;

    public static boolean isGhostModeEnabled() {
        return MessagesController.getGlobalMainSettings().getBoolean("ozodgramGhostModeEnabled", false);
    }

    public static void setGhostModeEnabled(boolean enabled) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("ozodgramGhostModeEnabled", enabled).apply();
    }

    public static boolean isMessageHistoryEnabled() {
        return MessagesController.getGlobalMainSettings().getBoolean("ozodgramMessageHistoryEnabled", false);
    }

    public static void setMessageHistoryEnabled(boolean enabled) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("ozodgramMessageHistoryEnabled", enabled).apply();
    }

    public static boolean isEditedMessageHistoryEnabled() {
        return isMessageHistoryEnabled() && MessagesController.getGlobalMainSettings().getBoolean("ozodgramEditedHistoryEnabled", true);
    }

    public static void setEditedMessageHistoryEnabled(boolean enabled) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("ozodgramEditedHistoryEnabled", enabled).apply();
    }

    public static boolean isDeletedMessageHistoryEnabled() {
        return isMessageHistoryEnabled() && MessagesController.getGlobalMainSettings().getBoolean("ozodgramDeletedHistoryEnabled", true);
    }

    public static void setDeletedMessageHistoryEnabled(boolean enabled) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("ozodgramDeletedHistoryEnabled", enabled).apply();
    }

    public static int getInterfaceFont() {
        return MessagesController.getGlobalMainSettings().getInt("ozodgramInterfaceFont", 0);
    }

    public static void setInterfaceFont(int font) {
        MessagesController.getGlobalMainSettings().edit().putInt("ozodgramInterfaceFont", Math.max(0, Math.min(font, 3))).apply();
        AndroidUtilities.mediumTypeface = null;
    }

    public static String getInterfaceFontName() {
        switch (getInterfaceFont()) {
            case 1: return "Mono";
            case 2: return "Condensed";
            case 3: return "Bold";
            default: return "Classic";
        }
    }

    public static void logSnapshot(int account, TLRPC.Message message) {
        if (!isDeletedMessageHistoryEnabled() || message == null) {
            return;
        }
        long dialogId = MessageObject.getDialogId(message);
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            storage.getDatabase().executeFast(String.format(Locale.US,
                "DELETE FROM ozodgram_message_history WHERE account = %d AND dialog_id = %d AND message_id = %d AND event_type = %d",
                account, dialogId, message.id, EVENT_SNAPSHOT)).stepThis().dispose();
            insertMessage(storage, account, dialogId, message.id, EVENT_SNAPSHOT, message);
        });
    }

    public static void logEdited(int account, TLRPC.Message message) {
        if (!isEditedMessageHistoryEnabled() || message == null) {
            return;
        }
        long dialogId = MessageObject.getDialogId(message);
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> insertMessage(
            storage, account, dialogId, message.id, EVENT_EDITED, message));
    }

    public static void logDeleted(int account, long dialogId, ArrayList<Integer> messageIds) {
        if (!isDeletedMessageHistoryEnabled() || messageIds == null || messageIds.isEmpty()) {
            return;
        }
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            for (Integer messageId : messageIds) {
                String where = dialogId == 0
                    ? String.format(Locale.US, "account = %d AND message_id = %d", account, messageId)
                    : String.format(Locale.US, "account = %d AND dialog_id = %d AND message_id = %d", account, dialogId, messageId);
                org.telegram.SQLite.SQLiteCursor cursor = storage.getDatabase().queryFinalized(
                    "SELECT dialog_id, data FROM ozodgram_message_history WHERE " + where + " AND event_type = " + EVENT_SNAPSHOT +
                    " ORDER BY event_time DESC LIMIT 1");
                if (cursor.next()) {
                    long deletedDialogId = cursor.longValue(0);
                    NativeByteBuffer data = cursor.byteBufferValue(1);
                    if (data != null) {
                        TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                        data.reuse();
                        if (message != null) {
                            insertMessage(storage, account, deletedDialogId, messageId, EVENT_DELETED, message);
                        }
                    }
                }
                cursor.dispose();
            }
        });
    }

    private static void insertMessage(MessagesStorage storage, int account, long dialogId, int messageId,
                                      int eventType, TLRPC.Message message) {
        NativeByteBuffer data = new NativeByteBuffer(message.getObjectSize());
        message.serializeToStream(data);
        SQLitePreparedStatement statement = storage.getDatabase().executeFast(
            "INSERT OR REPLACE INTO ozodgram_message_history(account, dialog_id, message_id, event_type, event_time, data) VALUES(?, ?, ?, ?, ?, ?)");
        statement.bindInteger(1, account);
        statement.bindLong(2, dialogId);
        statement.bindInteger(3, messageId);
        statement.bindInteger(4, eventType);
        statement.bindLong(5, ConnectionsManager.getInstance(account).getCurrentTime());
        statement.bindByteBuffer(6, data);
        statement.step();
        statement.dispose();
        data.reuse();
    }
}
