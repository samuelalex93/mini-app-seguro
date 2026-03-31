package com.example.miniappseguro;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import okhttp3.CertificatePinner;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText editNome, editRA;
    private TextView textResultado;
    private SharedPreferences encryptedPrefs;
    private OkHttpClient client;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editNome = findViewById(R.id.editNome);
        editRA = findViewById(R.id.editRA);
        textResultado = findViewById(R.id.textResultado);

        initEncryptedPrefs();

        findViewById(R.id.btnSalvar).setOnClickListener(v -> salvarDados());
        findViewById(R.id.btnRecuperar).setOnClickListener(v -> recuperarDados());
        findViewById(R.id.btnRequest).setOnClickListener(v -> testarSSLPinning());
        findViewById(R.id.btnVerCriptografado)
                .setOnClickListener(v -> verDadosCriptografados());
    }

    private void initEncryptedPrefs() {
        try {
            MasterKey masterKey = new MasterKey.Builder(this)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            encryptedPrefs = EncryptedSharedPreferences.create(
                    this,
                    "secret_shared_prefs",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void salvarDados() {
        String nome = editNome.getText().toString();
        String ra = editRA.getText().toString();

        encryptedPrefs.edit().putString("nome", nome).apply();
        encryptedPrefs.edit().putString("ra", ra).apply();

        Toast.makeText(this, "Dados salvos com segurança!", Toast.LENGTH_SHORT).show();
    }

    private void recuperarDados() {
        String nome = encryptedPrefs.getString("nome", "Não encontrado");
        String ra = encryptedPrefs.getString("ra", "Não encontrado");
        textResultado.setText("Nome: " + nome + "\nRA: " + ra);
    }

    private void verDadosCriptografados() {
        try {
            String filePath = getApplicationInfo().dataDir + "/shared_prefs/secret_shared_prefs.xml";

            java.io.File file = new java.io.File(filePath);

            if (!file.exists()) {
                textResultado.setText("Arquivo não encontrado!");
                return;
            }

            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file));
            StringBuilder content = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }

            reader.close();

            textResultado.setText("Conteúdo CRIPTOGRAFADO:\n\n" + content.toString());

        } catch (Exception e) {
            e.printStackTrace();
            textResultado.setText("Erro ao ler dados criptografados!");
        }
    }

    private void setupHttpClient() {
        String hostname = "viacep.com.br";

        CertificatePinner certificatePinner = new CertificatePinner.Builder()
                .add(hostname, "sha256/PbI5NFm2HY9wCF7GFZzBa5zjzOQbRB3yfdex7cVschA=")
                .build();

        client = new OkHttpClient.Builder()
                .certificatePinner(certificatePinner)
                .build();
    }

    private void testarSSLPinning() {
        if (client == null) setupHttpClient();

        Request request = new Request.Builder()
                .url("https://viacep.com.br/ws/01001000/json/")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                String mensagemErro;
                if (e.getMessage() != null && e.getMessage().contains("Certificate pinning failure")) {
                    mensagemErro = "ALERTA DE SEGURANÇA: Conexão interceptada!";
                } else {
                    mensagemErro = "Erro de conexão: Verifique sua internet.";
                }

                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, mensagemErro, Toast.LENGTH_LONG).show();
                    if (textResultado != null) {
                        textResultado.setText(mensagemErro);
                    }
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Sucesso! Certificado validado.", Toast.LENGTH_SHORT).show();
                        if (textResultado != null) {
                            textResultado.setText("Conexão Segura OK!");
                        }
                    });
                }
            }
        });
    }
}