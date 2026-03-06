package com.altabus.motorista;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText etCpf;
    private Button btnLogin;
    private SupabaseHelper supabaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etCpf = findViewById(R.id.etCpf);
        btnLogin = findViewById(R.id.btnLogin);
        supabaseHelper = new SupabaseHelper();

        btnLogin.setOnClickListener(v -> validarLogin());
    }

    private void validarLogin() {
        String cpf = etCpf.getText().toString().trim();

        if (cpf.length() != 11) {
            Toast.makeText(this, "CPF inválido. Digite 11 números.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Desativa o botão enquanto carrega para evitar cliques duplos
        btnLogin.setEnabled(false);
        btnLogin.setText("VERIFICANDO...");

        supabaseHelper.checkDriverByCpf(cpf, new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Erro de conexão com o servidor", Toast.LENGTH_SHORT).show();
                    // Erro de internet: reativa o botão para o usuário tentar de novo
                    resetarBotao();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    String responseData = response.body().string();
                    try {
                        JSONArray jsonArray = new JSONArray(responseData);

                        // Se o array estiver vazio, o CPF não existe no banco
                        if (jsonArray.length() == 0) {
                            runOnUiThread(() -> {
                                Toast.makeText(MainActivity.this, "Motorista não cadastrado!", Toast.LENGTH_LONG).show();
                                // Erro de CPF não encontrado: reativa o botão
                                resetarBotao();
                            });
                        } else {
                            // Sucesso! Achou o motorista.
                            JSONObject driver = jsonArray.getJSONObject(0);
                            String driverId = driver.getString("id");
                            String driverName = driver.getString("name");

                            runOnUiThread(() -> {
                                Toast.makeText(MainActivity.this, "Bem-vindo, " + driverName, Toast.LENGTH_SHORT).show();

                                // Inicia a tela Home passando o ID e o Nome do motorista
                                Intent intent = new Intent(MainActivity.this, HomeActivity.class);
                                intent.putExtra("DRIVER_ID", driverId);
                                intent.putExtra("DRIVER_NAME", driverName);
                                startActivity(intent);

                                // Fecha a página de login para que o motorista não volte a ela acidentalmente
                                finish();
                            });
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        runOnUiThread(() -> resetarBotao());
                    }
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Erro no servidor", Toast.LENGTH_SHORT).show();
                        resetarBotao();
                    });
                }
            }
        });
    }

    private void resetarBotao() {
        btnLogin.setEnabled(true);
        btnLogin.setText("ENTRAR");
    }
}