package com.example.ac_apimvc_sebastianfernandez_1811;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ArrayList<Producto> listaProductos = new ArrayList<>();
    private ProductoAdapter adapter;

    // URL de la API
    private static final String API_URL = "http://demomovilpuntocom.somee.com/api/products";

    private EditText txtProducto, txtPrecio, txtStock, txtDescripcion;
    private Button btnAgregar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerViewProductos);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        txtProducto = findViewById(R.id.txtProducto);
        txtPrecio = findViewById(R.id.txtPrecio);
        txtStock = findViewById(R.id.txtUnidad);
        txtDescripcion = findViewById(R.id.txtCategoria);
        btnAgregar = findViewById(R.id.btnAgregar);

        adapter = new ProductoAdapter(listaProductos);
        recyclerView.setAdapter(adapter);

        cargarProductos();

        btnAgregar.setOnClickListener(v -> agregarProducto());
    }

    /**
     * Carga la lista de productos desde la API (GET).
     */
    private void cargarProductos() {
        new Thread(() -> {
            try {
                URL url = new URL(API_URL);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("GET");
                con.setConnectTimeout(5000);
                con.setReadTimeout(5000);

                int code = con.getResponseCode();
                InputStream stream = (code >= 200 && code < 300) ? con.getInputStream() : con.getErrorStream();

                if (stream == null) {
                     // Si no hay body de error, mostramos solo el código
                     runOnUiThread(() -> Toast.makeText(MainActivity.this, "Error del servidor: " + code, Toast.LENGTH_LONG).show());
                     return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                StringBuilder respuesta = new StringBuilder();
                String linea;
                while ((linea = reader.readLine()) != null) {
                    respuesta.append(linea);
                }
                reader.close();

                if (code >= 200 && code < 300) {
                    JSONArray array = new JSONArray(respuesta.toString());
                    ArrayList<Producto> nuevos = new ArrayList<>();

                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        
                        int id = obj.optInt("id", 0);
                        String name = obj.optString("name", "Sin nombre");
                        String description = obj.optString("description", "");
                        String stock = obj.optString("stock", "0");
                        double price = obj.optDouble("price", 0.0);

                        Producto p = new Producto(id, name, description, stock, price);
                        nuevos.add(p);
                    }

                    runOnUiThread(() -> {
                        listaProductos.clear();
                        listaProductos.addAll(nuevos);
                        adapter.notifyDataSetChanged();
                    });
                } else {
                    Log.e("API_ERROR", "Code: " + code + " Body: " + respuesta.toString());
                    String msg = respuesta.toString(); // Para capturar en lambda
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Error API (" + code + "): " + msg, Toast.LENGTH_LONG).show());
                }

            } catch (Exception e) {
                e.printStackTrace();
                Log.e("API_EXCEPTION", "Error: " + e.getMessage());
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this,
                                "Excepción al cargar: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    /**
     * Agrega un producto enviando un POST a la API.
     */
    private void agregarProducto() {
        String nombre = txtProducto.getText().toString().trim();
        String precioStr = txtPrecio.getText().toString().trim();
        String stock = txtStock.getText().toString().trim();
        String descripcion = txtDescripcion.getText().toString().trim();

        if (nombre.isEmpty() || precioStr.isEmpty()) {
            Toast.makeText(this, "Nombre y Precio son requeridos", Toast.LENGTH_SHORT).show();
            return;
        }

        double precio;
        try {
            precio = Double.parseDouble(precioStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Precio inválido", Toast.LENGTH_SHORT).show();
            return;
        }

        // JSON para el cuerpo de la petición
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("name", nombre);
            jsonBody.put("description", descripcion);
            jsonBody.put("stock", stock);
            jsonBody.put("price", precio);
        } catch (Exception e) {
            e.printStackTrace();
        }

        new Thread(() -> {
            try {
                URL url = new URL(API_URL);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("POST");
                con.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                con.setRequestProperty("Accept", "application/json");
                con.setDoOutput(true); 

                try(OutputStream os = con.getOutputStream()) {
                    byte[] input = jsonBody.toString().getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int code = con.getResponseCode();
                
                InputStream stream = (code >= 200 && code < 300) ? con.getInputStream() : con.getErrorStream();
                StringBuilder respuesta = new StringBuilder();
                
                if (stream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                    String linea;
                    while ((linea = reader.readLine()) != null) {
                        respuesta.append(linea);
                    }
                    reader.close();
                }

                runOnUiThread(() -> {
                    if (code == HttpURLConnection.HTTP_CREATED || code == HttpURLConnection.HTTP_OK) {
                        Toast.makeText(MainActivity.this, "Producto registrado!", Toast.LENGTH_SHORT).show();
                        txtProducto.setText("");
                        txtPrecio.setText("");
                        txtStock.setText("");
                        txtDescripcion.setText("");
                        cargarProductos(); 
                    } else {
                         Log.e("API_POST_ERROR", "Code: " + code + " Body: " + respuesta.toString());
                        Toast.makeText(MainActivity.this, "Error al guardar (" + code + "): " + respuesta.toString(), Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> 
                    Toast.makeText(MainActivity.this, "Error de conexión: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }
}
