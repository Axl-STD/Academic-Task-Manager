<?php
header('Content-Type: application/json');
require 'db.php';

// Obtener datos (Soporta tanto POST normal como JSON desde Retrofit)
$username = $_POST['username'] ?? '';
$password = $_POST['password'] ?? '';


if (empty($username)) {
    $json = json_decode(file_get_contents('php://input'), true);
    $username = $json['username'] ?? '';
    $password = $json['password'] ?? '';
}

if (empty($username) || empty($password)) {
    echo json_encode(["status" => "error", "message" => "Faltan datos"]);
    exit;
}

// 1. EL CAMBIO: Agregamos 'email' a la consulta SELECT
$stmt = $db->prepare("SELECT id, username, full_name, email, role, profile_image, password FROM users WHERE username = ? OR email = ?");
$stmt->execute([$username, $username]); 
$user = $stmt->fetch(PDO::FETCH_ASSOC);

if ($user && $password == $user['password']) {
    unset($user['password']); 
    
    $user['id'] = (int)$user['id'];

    echo json_encode([
        "status" => "success",
        "token" => bin2hex(random_bytes(16)), 
        "user" => $user
    ]);
} else {
    http_response_code(401); 
    echo json_encode(["status" => "error", "message" => "Credenciales incorrectas"]);
}
?>