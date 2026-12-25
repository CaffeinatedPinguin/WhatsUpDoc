// The health check of the backend image: a distroless runtime has no shell, wget or curl.
void main() throws Exception {
    var url = java.net.URI.create("http://127.0.0.1:8080/healthz").toURL();
    var connection = (java.net.HttpURLConnection) url.openConnection();
    connection.setConnectTimeout(2000);
    connection.setReadTimeout(2000);
    System.exit(connection.getResponseCode() == 200 ? 0 : 1);
}
