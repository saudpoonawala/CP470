package com.example.androidassignments;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class MessageFragment extends Fragment {

    public static final String MESSAGE = "message";
    public static final String MESSAGE_ID = "message_id";

    public interface DeleteListener {
        void deleteMessage(long id);
    }

    public MessageFragment() {
        // Required empty constructor.
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_message,
                container,
                false
        );

        TextView messageText =
                view.findViewById(R.id.fragmentMessageText);

        TextView messageId =
                view.findViewById(R.id.fragmentMessageId);

        Button deleteButton =
                view.findViewById(R.id.deleteMessageButton);

        Bundle arguments = requireArguments();

        String message = arguments.getString(MESSAGE, "");
        long id = arguments.getLong(MESSAGE_ID, -1);

        messageText.setText(message);
        messageId.setText("ID: " + id);

        deleteButton.setEnabled(id != -1);

        deleteButton.setOnClickListener(v -> {

            Activity activity = requireActivity();

            if (activity instanceof DeleteListener) {

                // Tablet: delete through ChatWindow.
                ((DeleteListener) activity).deleteMessage(id);

                getParentFragmentManager()
                        .beginTransaction()
                        .remove(this)
                        .commit();

            } else {

                // Phone: return the database ID.
                Intent result = new Intent();
                result.putExtra(MESSAGE_ID, id);

                activity.setResult(Activity.RESULT_OK, result);
                activity.finish();
            }
        });

        return view;
    }
}