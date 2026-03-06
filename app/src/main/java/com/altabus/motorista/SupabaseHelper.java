package com.altabus.motorista;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public class SupabaseHelper {

    // URL corrigida com /rest/v1
    private static final String SUPABASE_URL = "https://gwvldjjnowxrruxzsnjm.supabase.co/rest/v1";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Imd3dmxkampub3d4cnJ1eHpzbmptIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzI4MjY1MTUsImV4cCI6MjA4ODQwMjUxNX0.5qfs1sUaQzZNwSBUBlECeVLMJx8g-NmiwVLcAu5_oFQ";

    private final OkHttpClient client;

    public SupabaseHelper() {
        this.client = new OkHttpClient();
    }

    // Método para buscar se o CPF existe na tabela "drivers"
    public void checkDriverByCpf(String cpf, Callback callback) {
        // Monta a URL da API REST do Supabase filtrando pelo CPF
        String url = SUPABASE_URL + "/drivers?cpf=eq." + cpf + "&select=*";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                .build();

        // Executa a chamada em segundo plano para não travar o app
        client.newCall(request).enqueue(callback);
    }

    // Método para buscar as linhas de autocarro ativas
    public void getBusLines(Callback callback) {
        String url = SUPABASE_URL + "/bus_lines?select=*";

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                .build();

        client.newCall(request).enqueue(callback);
    }

    // Método para atualizar a posição do autocarro (Upsert)
    public void updateLocation(String busId, String lineId, String driverId, double lat, double lng) {
        String url = SUPABASE_URL + "/active_buses";

        // Monta o JSON com os dados
        String json = "{"
                + "\"id\":\"" + busId + "\","
                + "\"line_id\":\"" + lineId + "\","
                + "\"driver_id\":\"" + driverId + "\","
                + "\"latitude\":" + lat + ","
                + "\"longitude\":" + lng
                + "}";

        okhttp3.RequestBody body = okhttp3.RequestBody.create(json, okhttp3.MediaType.parse("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                .addHeader("Prefer", "resolution=merge-duplicates") // Faz um UPSERT (Insere ou Atualiza se já existir)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, java.io.IOException e) {}
            @Override public void onResponse(Call call, okhttp3.Response response) {
                if (response.body() != null) response.body().close(); // Evita vazamento de memória
            }
        });
    }

    // Método para remover o autocarro do mapa ao encerrar a viagem
    public void deleteLocation(String busId) {
        String url = SUPABASE_URL + "/active_buses?id=eq." + busId;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                .delete()
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, java.io.IOException e) {}
            @Override public void onResponse(Call call, okhttp3.Response response) {
                if (response.body() != null) response.body().close();
            }
        });
    }
}
