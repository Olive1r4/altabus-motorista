package com.altabus.motorista;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private Spinner spinnerLines;
    private Button btnStart, btnStop;
    private SupabaseHelper supabaseHelper;

    // Listas para guardar o Nome e o ID da linha selecionada
    private List<String> lineNames = new ArrayList<>();
    private List<String> lineIds = new ArrayList<>();

    private String driverId;
    private String driverName;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        tvWelcome = findViewById(R.id.tvWelcome);
        spinnerLines = findViewById(R.id.spinnerLines);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);

        supabaseHelper = new SupabaseHelper();

        // Receber os dados do motorista passados pelo ecrã de Login
        driverId = getIntent().getStringExtra("DRIVER_ID");
        driverName = getIntent().getStringExtra("DRIVER_NAME");

        if (driverName != null) {
            tvWelcome.setText("Olá, " + driverName);
        }

        carregarLinhas();
        pedirPermissoesDeLocalizacao();

        btnStart.setOnClickListener(v -> iniciarViagem());
        btnStop.setOnClickListener(v -> encerrarViagem());
    }

    private void pedirPermissoesDeLocalizacao() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    private void carregarLinhas() {
        supabaseHelper.getBusLines(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> Toast.makeText(HomeActivity.this, "Erro ao carregar linhas", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONArray jsonArray = new JSONArray(response.body().string());
                        lineNames.clear();
                        lineIds.clear();

                        for (int i = 0; i < jsonArray.length(); i++) {
                            JSONObject line = jsonArray.getJSONObject(i);
                            lineIds.add(line.getString("id"));
                            lineNames.add(line.getString("name"));
                        }

                        // Atualiza a interface gráfica com as linhas carregadas
                        runOnUiThread(() -> {
                            ArrayAdapter<String> adapter = new ArrayAdapter<>(HomeActivity.this, android.R.layout.simple_spinner_dropdown_item, lineNames);
                            spinnerLines.setAdapter(adapter);
                        });

                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }
            }
        });
    }

    private void iniciarViagem() {
        if (lineIds.isEmpty()) {
            Toast.makeText(this, "Nenhuma linha disponível", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedPosition = spinnerLines.getSelectedItemPosition();
        String selectedLineId = lineIds.get(selectedPosition);

        // Gera um ID único aleatório para representar este ônibus no mapa durante esta viagem específica
        String currentBusId = java.util.UUID.randomUUID().toString();

        // Prepara a "Intenção" de ligar o motor do GPS (o TrackingService) e envia os dados para ele
        Intent serviceIntent = new Intent(this, TrackingService.class);
        serviceIntent.putExtra("BUS_ID", currentBusId);
        serviceIntent.putExtra("LINE_ID", selectedLineId);
        serviceIntent.putExtra("DRIVER_ID", driverId);

        // Inicia o serviço de forma que o Android não feche (Foreground Service)
        ContextCompat.startForegroundService(this, serviceIntent);

        // Altera a interface visual para o modo "Em Viagem"
        btnStart.setVisibility(View.GONE);
        btnStop.setVisibility(View.VISIBLE);
        spinnerLines.setEnabled(false); // Impede que o motorista troque de linha com o ônibus andando
        Toast.makeText(this, "Viagem Iniciada! Rastreamento ativo.", Toast.LENGTH_SHORT).show();
    }

    private void encerrarViagem() {
        // Manda o Android parar o serviço de GPS imediatamente
        // O próprio TrackingService, ao ser destruído, vai acessar o Supabase e apagar a localização!
        Intent serviceIntent = new Intent(this, TrackingService.class);
        stopService(serviceIntent);

        // Restaura a interface visual para o modo de espera
        btnStop.setVisibility(View.GONE);
        btnStart.setVisibility(View.VISIBLE);
        spinnerLines.setEnabled(true);
        Toast.makeText(this, "Viagem Encerrada! Ônibus fora do mapa.", Toast.LENGTH_SHORT).show();
    }
}