<?php
header('Content-Type: application/json');
require 'db.php';

// Capturar el JSON enviado por Retrofit
$json = json_decode(file_get_contents('php://input'), true);

$username = $json['username'] ?? '';
$fullName = $json['full_name'] ?? '';
$email = $json['email'] ?? '';
$password = $json['password'] ?? '';
$role = $json['role'] ?? 'user';

// Validar que no haya campos vacíos
if (empty($username) || empty($fullName) || empty($email) || empty($password)) {
    http_response_code(400);
    echo json_encode(["status" => "error", "message" => "Todos los campos son obligatorios"]);
    exit;
}

try {
    // 1. Verificar si el usuario o email ya existe para evitar duplicados
    $stmt = $db->prepare("SELECT id FROM users WHERE username = ? OR email = ?");
    $stmt->execute([$username, $email]);
    if ($stmt->fetch()) {
        http_response_code(409); // Conflict
        echo json_encode(["status" => "error", "message" => "El nombre de usuario o el correo ya están registrados"]);
        exit;
    }

    // 2. Insertar el nuevo usuario
    $stmt = $db->prepare("INSERT INTO users (username, full_name, email, role, password) VALUES (?, ?, ?, ?, ?)");
    $stmt->execute([$username, $fullName, $email, $role, $password]);
    
    // Obtener el ID generado
    $newId = $db->lastInsertId();

    // 3. Responder con el objeto Usuario (lo que espera Response<User> en Kotlin)
    echo json_encode([
        "id" => (int)$newId,
        "username" => $username,
        "full_name" => $fullName,
        "email" => $email,
        "role" => $role
    ]);

} catch (PDOException $e) {
    http_response_code(500);
    echo json_encode(["status" => "error", "message" => "Error en la base de datos: " . $e->getMessage()]);
}
?>