package com.filemanagement.api;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

/**
 * Central HTTP client for communicating with the Spring Boot server.
 * Handles JWT token management, JSON serialization, and multipart uploads.
 * 
 * Replaces all direct JDBC/DAO access in the JavaFX client.
 */
public class ApiClient {

    private static ApiClient instance;

    private final HttpClient httpClient;
    private String baseUrl;
    private String jwtToken;
    private int timeoutSeconds = 30;

    private ApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        loadConfig();
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) {
            instance = new ApiClient();
        }
        return instance;
    }

    /**
     * Load server URL with multi-tiered resolution:
     * 1. System property: -Dserver.url=http://...
     * 2. Environment variable: SERVER_URL
     * 3. External server.properties in current directory (for distributed .jar)
     * 4. Bundled /server.properties inside classpath
     * 5. Fallback: http://localhost:8443
     */
    private void loadConfig() {
        // 1. System property
        String sysUrl = System.getProperty("server.url");
        if (sysUrl != null && !sysUrl.isBlank()) {
            this.baseUrl = sysUrl.trim();
            System.out.println("[ApiClient] Using system property server.url: " + this.baseUrl);
            return;
        }

        // 2. Environment variable
        String envUrl = System.getenv("SERVER_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            this.baseUrl = envUrl.trim();
            System.out.println("[ApiClient] Using env SERVER_URL: " + this.baseUrl);
            return;
        }

        // 3. External server.properties in working directory
        File extFile = new File("server.properties");
        if (extFile.exists() && extFile.isFile()) {
            try (InputStream is = new FileInputStream(extFile)) {
                Properties props = new Properties();
                props.load(is);
                this.baseUrl = props.getProperty("server.url", "http://localhost:8443");
                this.timeoutSeconds = Integer.parseInt(props.getProperty("server.timeout", "30000")) / 1000;
                System.out.println("[ApiClient] Using external server.properties: " + this.baseUrl);
                return;
            } catch (Exception ignored) {}
        }

        // 4. Bundled resource
        try (InputStream is = getClass().getResourceAsStream("/server.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                this.baseUrl = props.getProperty("server.url", "http://localhost:8443");
                this.timeoutSeconds = Integer.parseInt(
                        props.getProperty("server.timeout", "30000")) / 1000;
            } else {
                this.baseUrl = "http://localhost:8443";
            }
        } catch (IOException e) {
            this.baseUrl = "http://localhost:8443";
        }
    }

    // ---- Token Management ----

    public void setJwtToken(String token) {
        this.jwtToken = token;
    }

    public String getJwtToken() {
        return jwtToken;
    }

    public void clearToken() {
        this.jwtToken = null;
    }

    public boolean isAuthenticated() {
        return jwtToken != null && !jwtToken.isEmpty();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    // ---- HTTP Methods ----

    /**
     * Send a GET request.
     */
    public HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = buildRequest(path)
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Send a POST request with JSON body.
     */
    public HttpResponse<String> post(String path, String jsonBody) throws IOException, InterruptedException {
        HttpRequest request = buildRequest(path)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Send a PUT request with JSON body.
     */
    public HttpResponse<String> put(String path, String jsonBody) throws IOException, InterruptedException {
        HttpRequest request = buildRequest(path)
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Send a DELETE request.
     */
    public HttpResponse<String> delete(String path) throws IOException, InterruptedException {
        HttpRequest request = buildRequest(path)
                .DELETE()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Upload a file using multipart/form-data — overload accepting java.io.File + field name.
     * Used for avatar uploads.
     */
    public HttpResponse<String> uploadFile(String path, java.io.File file, String fieldName)
            throws IOException, InterruptedException {
        return uploadFile(path, file.toPath(), null);
    }

    /**
     * Upload a file using multipart/form-data.
     */
    public HttpResponse<String> uploadFile(String path, Path filePath,
                                            Map<String, String> formFields)
            throws IOException, InterruptedException {
        
        String boundary = "----FormBoundary" + UUID.randomUUID().toString().replace("-", "");
        
        // Build multipart body
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        
        // Add form fields
        if (formFields != null) {
            for (Map.Entry<String, String> entry : formFields.entrySet()) {
                if (entry.getValue() != null) {
                    baos.write(("--" + boundary + "\r\n").getBytes());
                    baos.write(("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"\r\n\r\n").getBytes());
                    baos.write((entry.getValue() + "\r\n").getBytes());
                }
            }
        }
        
        // Add file
        String filename = filePath.getFileName().toString();
        String contentType = Files.probeContentType(filePath);
        if (contentType == null) contentType = "application/octet-stream";
        
        baos.write(("--" + boundary + "\r\n").getBytes());
        baos.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n").getBytes());
        baos.write(("Content-Type: " + contentType + "\r\n\r\n").getBytes());
        baos.write(Files.readAllBytes(filePath));
        baos.write(("\r\n--" + boundary + "--\r\n").getBytes());
        
        byte[] body = baos.toByteArray();
        
        HttpRequest request = buildRequest(path)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .build();
        
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Download a file (returns InputStream).
     */
    public HttpResponse<InputStream> downloadFile(String path) throws IOException, InterruptedException {
        HttpRequest request = buildRequest(path)
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
    }

    // ---- Helper Methods ----

    /**
     * Build a base request with common headers (Authorization, Accept).
     */
    private HttpRequest.Builder buildRequest(String path) {
        String url = baseUrl + path;
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Accept", "application/json");

        if (jwtToken != null && !jwtToken.isEmpty()) {
            builder.header("Authorization", "Bearer " + jwtToken);
        }

        return builder;
    }

    /**
     * Check if the server is reachable.
     */
    public boolean testConnection() {
        try {
            HttpResponse<String> response = get("/api/health");
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }
}
