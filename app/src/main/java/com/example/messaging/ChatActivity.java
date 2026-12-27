package com.example.messaging;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.messaging.database.AppDatabase;
import com.example.messaging.database.Conversation;
import com.example.messaging.database.Message;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatActivity extends AppCompatActivity {

    private long conversationId;
    private String contactName;

    private RecyclerView messageList;
    private MessageAdapter adapter;
    private EditText inputMessage;
    private Button btnSend;
    private ImageButton btnAttach;

    private AppDatabase db;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        conversationId = getIntent().getLongExtra("conversation_id", -1);
        contactName = getIntent().getStringExtra("contact_name");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(contactName != null ? contactName : "المحادثة");
            getSupportActionBar().setSubtitle("متصل");
        }

        messageList = findViewById(R.id.message_list);
        inputMessage = findViewById(R.id.input_message);
        btnSend = findViewById(R.id.btn_send);
        btnAttach = findViewById(R.id.btn_attach);

        messageList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(this);
        messageList.setAdapter(adapter);

        btnSend.setOnClickListener(v -> sendMessage());
        btnAttach.setOnClickListener(v ->
                Toast.makeText(this, "مرفق قادم قريباً", Toast.LENGTH_SHORT).show());

        db = App.getInstance().database;
        loadMessages();
    }

    Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadMessages() {
        new Thread(() -> {
            List<essage> list = db.messageDao().getMessagesForConversation(conversationId);
            mainHandler.post() -> adapter.setMessages(list);
        }).start();
    }

    private void sendMessage() {
        String text = inputMessage.getText() != null
                ? inputMessage.getText().toString().trim() : "";
        if (TextUtils.isEmpty(text)) return;

        inputMessage.setText("");

        Message msg = new Message();
        msg.conversationId = conversationId;
        msg.text = text;
        msg.isSentByMe = true;
        msg.status = "sent";
        msg.timestamp = System.currentTimeMillis();

        new Thread(() -> {
            long id = db.messageDao().insert(msg);
            msg.id = id;

            Conversation c = db.conversationDao().getById(conversationId);
            if (c != null) {
                c.lastMessage = text;
                c.lastMessageTime = System.currentTimeMillis();
                c.updatedAt = System.currentTimeMillis();
                db.conversationDao().update(c);
            }

            mainHandler.post(() -> {
                adapter.addMessage(msg);
                messageList.scrollToPosition(adapter.getItemCount() - 1);
            });
        }).start();
    }
}
