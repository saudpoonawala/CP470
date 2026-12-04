package com.example.androidassignments;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;

public class ChatWindow extends AppCompatActivity
        implements MessageFragment.DeleteListener {

    private static final String ACTIVITY_NAME = "ChatWindow";
    private static final int MESSAGE_REQUEST = 100;

    private ListView chatView;
    private EditText textInput;
    private Button sendButton;
    private ArrayList<String> chatMessages;

    private SQLiteDatabase database;
    private ChatDatabaseHelper databaseHelper;

    private Cursor cursor;
    private ChatAdapter adapter;
    private boolean isTablet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat_window);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        chatView = findViewById(R.id.chatView);
        textInput = findViewById(R.id.textInput);
        sendButton = findViewById(R.id.sendButton);

        // Detect whether the two-pane layout is loaded.
        isTablet = findViewById(R.id.messageFrame) != null;

        Log.i(ACTIVITY_NAME, "Tablet layout: " + isTablet);

        // Remove a restored fragment if the phone layout is loaded.
        if (!isTablet) {
            Fragment oldFragment = getSupportFragmentManager()
                    .findFragmentByTag("MessageFragment");

            if (oldFragment != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .remove(oldFragment)
                        .commitNow();
            }
        }

        chatMessages = new ArrayList<>();

        // Open the SQLite database.
        databaseHelper = new ChatDatabaseHelper(this);
        database = databaseHelper.getWritableDatabase();

        // Load previously saved messages.
        loadMessages();

        adapter = new ChatAdapter(this);
        chatView.setAdapter(adapter);

        // Send a new message.
        sendButton.setOnClickListener(v -> {

            String message = textInput.getText().toString().trim();

            if (!isValidMessage(message)) {
                return;
            }

            saveMessage(message);

            String reply = "Received: Thanks for your message!";
            saveMessage(reply);

            loadMessages();

            if (!chatMessages.isEmpty()) {
                chatView.smoothScrollToPosition(
                        chatMessages.size() - 1
                );
            }

            textInput.setText("");
        });

        // Assignment 3 Part 3: Select a message.
        chatView.setOnItemClickListener(
                (parent, view, position, id) -> {

                    if (id == -1) {
                        return;
                    }

                    String message = chatMessages.get(position);

                    Bundle bundle = new Bundle();

                    bundle.putString(
                            MessageFragment.MESSAGE,
                            message
                    );

                    bundle.putLong(
                            MessageFragment.MESSAGE_ID,
                            id
                    );

                    Log.i(ACTIVITY_NAME,
                            "Selected message ID: " + id);

                    if (isTablet) {

                        // Display the fragment on the same screen.
                        MessageFragment fragment =
                                new MessageFragment();

                        fragment.setArguments(bundle);

                        getSupportFragmentManager()
                                .beginTransaction()
                                .replace(
                                        R.id.messageFrame,
                                        fragment,
                                        "MessageFragment"
                                )
                                .commit();

                    } else {

                        // Open a separate activity on a phone.
                        Intent intent = new Intent(
                                ChatWindow.this,
                                MessageDetails.class
                        );

                        intent.putExtras(bundle);

                        startActivityForResult(
                                intent,
                                MESSAGE_REQUEST
                        );
                    }
                }
        );
    }

    // Load messages and maintain the database cursor.
    private void loadMessages() {

        if (cursor != null && !cursor.isClosed()) {
            cursor.close();
        }

        chatMessages.clear();

        cursor = database.query(
                ChatDatabaseHelper.TABLE_NAME,
                new String[]{
                        ChatDatabaseHelper.KEY_ID,
                        ChatDatabaseHelper.KEY_MESSAGE
                },
                null,
                null,
                null,
                null,
                ChatDatabaseHelper.KEY_ID + " ASC"
        );

        Log.i(ACTIVITY_NAME,
                "Cursor's column count = "
                        + cursor.getColumnCount());

        for (int i = 0; i < cursor.getColumnCount(); i++) {
            Log.i(ACTIVITY_NAME,
                    "Column name: " + cursor.getColumnName(i));
        }

        int messageColumn = cursor.getColumnIndexOrThrow(
                ChatDatabaseHelper.KEY_MESSAGE
        );

        while (cursor.moveToNext()) {

            String message = cursor.getString(messageColumn);

            chatMessages.add(message);

            Log.i(ACTIVITY_NAME, "SQL MESSAGE: " + message);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    // Insert a message into the SQLite database.
    private void saveMessage(String message) {

        ContentValues values = new ContentValues();

        values.put(ChatDatabaseHelper.KEY_MESSAGE, message);

        database.insert(
                ChatDatabaseHelper.TABLE_NAME,
                null,
                values
        );
    }

    // Delete a message using its actual database ID.
    @Override
    public void deleteMessage(long id) {

        int deletedRows = database.delete(
                ChatDatabaseHelper.TABLE_NAME,
                ChatDatabaseHelper.KEY_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        Log.i(ACTIVITY_NAME,
                "Deleted message ID: " + id
                        + ", rows deleted: " + deletedRows);

        // Refresh the ListView.
        loadMessages();

        // Remove the fragment from the tablet layout.
        if (isTablet) {

            Fragment fragment = getSupportFragmentManager()
                    .findFragmentById(R.id.messageFrame);

            if (fragment != null) {

                getSupportFragmentManager()
                        .beginTransaction()
                        .remove(fragment)
                        .commit();
            }
        }
    }

    // Receive the deletion result from MessageDetails.
    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == MESSAGE_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            long id = data.getLongExtra(
                    MessageFragment.MESSAGE_ID,
                    -1
            );

            if (id != -1) {
                deleteMessage(id);
            }
        }
    }

    public static boolean isValidMessage(String message) {
        return message != null && !message.trim().isEmpty();
    }

    @Override
    protected void onDestroy() {

        if (cursor != null && !cursor.isClosed()) {
            cursor.close();
        }

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }

    private class ChatAdapter extends ArrayAdapter<String> {

        public ChatAdapter(Context ctx) {
            super(ctx, 0);
        }

        @Override
        public int getCount() {
            return chatMessages.size();
        }

        @Override
        public String getItem(int position) {
            return chatMessages.get(position);
        }

        @Override
        public long getItemId(int position) {

            // Return the actual SQLite database ID.
            if (cursor != null
                    && !cursor.isClosed()
                    && cursor.moveToPosition(position)) {

                return cursor.getLong(
                        cursor.getColumnIndexOrThrow(
                                ChatDatabaseHelper.KEY_ID
                        )
                );
            }

            return -1;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @Override
        public View getView(
                int position,
                View convertView,
                ViewGroup parent
        ) {

            int layoutId = (position % 2 == 0)
                    ? R.layout.chat_row_incoming
                    : R.layout.chat_row_outgoing;

            View row = getLayoutInflater().inflate(
                    layoutId,
                    parent,
                    false
            );

            TextView messageView =
                    row.findViewById(R.id.messageText);

            messageView.setText(getItem(position));

            return row;
        }
    }
}
