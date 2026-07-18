<?php
header('Content-Type: application/json');
require 'db.php';

$id = $_GET['id'] ?? 0;

if ($id <= 0) {
    http_response_code(400);    echo json_encode(["status" => "error", "message" => "ID de tarea no válido"]);
    exit;
}

try {
  
    $stmt = $db->prepare("DELETE FROM tasks WHERE id = ?");
    $stmt->execute([$id]);

    if ($stmt->rowCount() > 0) {
        echo json_encode(["status" => "success", "message" => "Tarea eliminada correctamente"]);
    } else {
        http_response_code(404);
        echo json_encode(["status" => "error", "message" => "La tarea no existe"]);
    }
} catch (Exception $e) {
    http_response_code(500);
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>