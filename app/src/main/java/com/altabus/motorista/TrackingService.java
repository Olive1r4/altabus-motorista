package com.altabus.motorista;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class TrackingService extends Service {

    private static final String CHANNEL_ID = "AltabusTrackingChannel";
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private SupabaseHelper supabaseHelper;

    private String busId;
    private String lineId;
    private String driverId;

    @Override
    public void onCreate() {
        super.onCreate();
        supabaseHelper = new SupabaseHelper();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // O que acontece quando o GPS recebe uma nova coordenada
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;

                double lat = locationResult.getLastLocation().getLatitude();
                double lng = locationResult.getLastLocation().getLongitude();

                // Envia para o Supabase
                if (busId != null && lineId != null && driverId != null) {
                    supabaseHelper.updateLocation(busId, lineId, driverId, lat, lng);
                }
            }
        };
    }

    @SuppressLint("MissingPermission")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            busId = intent.getStringExtra("BUS_ID");
            lineId = intent.getStringExtra("LINE_ID");
            driverId = intent.getStringExtra("DRIVER_ID");
        }

        criarCanalDeNotificacao();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ALTABUS Motorista")
                .setContentText("A partilhar localização em tempo real...")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation) // Ícone padrão do Android
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        // Inicia o serviço em primeiro plano (impede que o Android o feche)
        startForeground(1, notification);

        requestLocationUpdates();

        return START_STICKY; // Se o sistema fechar por falta de memória, tenta reiniciar
    }

    @SuppressLint("MissingPermission")
    private void requestLocationUpdates() {
        // Configura o pedido de GPS: Alta precisão, a cada 10 segundos
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Para o GPS e remove o autocarro da base de dados
        if (fusedLocationClient != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        if (busId != null) {
            supabaseHelper.deleteLocation(busId);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Não usamos "Binding" neste tipo de serviço
    }

    private void criarCanalDeNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Rastreamento de Autocarro",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}