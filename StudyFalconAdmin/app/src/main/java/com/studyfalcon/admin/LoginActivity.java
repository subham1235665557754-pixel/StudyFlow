package com.studyfalcon.admin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

// Sign in with the Firebase Email/Password account that is the admin in your database rules
public class LoginActivity extends Activity {

    EditText em, pw;
    TextView go, msg;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Api.restore(this)) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setBackgroundColor(A.BG);
        root.setPadding(A.dp(this, 24), A.dp(this, 24), A.dp(this, 24), A.dp(this, 24));

        TextView logo = A.text(this, "S", 34, 0xFFFFFFFF, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(A.grad(this, A.ACC, 0xFFFF6FB5, 28));
        LinearLayout.LayoutParams lp = A.lp(this, A.dp(this, 72), A.dp(this, 72), 0, 0, 0, 16);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(logo, lp);
        TextView t = A.text(this, "STUDY FALCON Admin", 24, A.TXT, true);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        TextView s = A.text(this, "Sign in with your Firebase admin email", 13, A.SUB, false);
        s.setGravity(Gravity.CENTER);
        root.addView(s, A.lp(this, A.MATCH, A.WRAP, 0, 4, 0, 26));

        em = A.field(this, "Email", false);
        em.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        String old = Api.sp(this).getString("email", "");
        if (old.length() > 0) em.setText(old);
        root.addView(em, A.lp(this, A.MATCH, A.WRAP, 0, 0, 0, 10));
        pw = A.field(this, "Password", false);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(pw, A.lp(this, A.MATCH, A.WRAP, 0, 0, 0, 0));

        msg = A.text(this, "", 13, A.ERR, false);
        msg.setGravity(Gravity.CENTER);
        root.addView(msg, A.lp(this, A.MATCH, A.WRAP, 0, 12, 0, 0));

        go = A.btn(this, "Sign in", A.ACC);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                signIn();
            }
        });
        root.addView(go, A.lp(this, A.MATCH, A.WRAP, 0, 16, 0, 0));
        setContentView(root);
    }

    String friendly(String e) {
        if (e == null) return "Sign in failed";
        if (e.contains("INVALID_LOGIN_CREDENTIALS") || e.contains("INVALID_PASSWORD") || e.contains("EMAIL_NOT_FOUND"))
            return "Wrong email or password.\nMake sure this user exists in Firebase > Authentication.";
        if (e.contains("INVALID_EMAIL")) return "That email is not valid.";
        if (e.contains("TOO_MANY_ATTEMPTS")) return "Too many attempts. Wait a bit and try again.";
        if (e.contains("OPERATION_NOT_ALLOWED")) return "Turn on Email/Password in Firebase > Authentication > Sign-in method.";
        return e;
    }

    void signIn() {
        String e = em.getText().toString().trim();
        String p = pw.getText().toString();
        if (e.length() == 0 || p.length() == 0) {
            msg.setText("Enter your email and password");
            return;
        }
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (getCurrentFocus() != null) im.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        msg.setText("");
        go.setText("Signing in...");
        go.setEnabled(false);
        Api.login(this, e, p, new Api.CB() {
            public void done(String r, String err) {
                if (isFinishing()) return;
                go.setEnabled(true);
                go.setText("Sign in");
                if (err != null) {
                    msg.setText(friendly(err));
                    return;
                }
                startActivity(new Intent(LoginActivity.this, HomeActivity.class));
                finish();
            }
        });
    }
}
