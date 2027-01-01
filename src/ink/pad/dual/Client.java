package ink.pad.dual;

import android.view.inputmethod.EditorInfo;

enum Client {
    CHATGPT("com.openai.chatgpt", "ChatGPT"),
    CLAUDE("com.anthropic.claude", "Claude");

    final String pkg, label;
    Client(String pkg, String label){ this.pkg=pkg; this.label=label; }

    static Client from(EditorInfo editor){
        if(editor!=null) for(Client client:values())
            if(client.pkg.equals(editor.packageName)) return client;
        return null;
    }
}
