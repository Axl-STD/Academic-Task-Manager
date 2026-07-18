<?php
header('Content-Type: application/json');
require 'db.php';

// Leer los datos del cuerpo de la petición (JSON)
$json = file_get_contents('php://input');
$data = json_decode($json, true);

if (!isset($data['name']) || !isset($data['teacher_id'])) {
    http_response_code(400);
    echo json_encode(["status" => "error", "message" => "Datos incompletos (nombre o teacher_id)"]);
    exit;
}

try {
    // Usar INSERT INTO ... RETURNING id si usas PostgreSQL/Supabase
    // O simplemente obtener el lastInsertId si usas MySQL
    $stmt = $db->prepare("INSERT INTO sections (name, teacher_id) VALUES (?, ?)");
    $stmt->execute([$data['name'], $data['teacher_id']]);
    
    // Obtenemos el ID generado
    $newId = $db->lastInsertId(); 
    
    // Si usas Supabase/PostgreSQL directamente, es mejor el RETURNING en la consulta
    // pero lastInsertId funciona en la mayoría de PDO MySQL configurados.

    echo json_encode([
        "status" => "success", 
        "id" => (int)$newId,
        "name" => $data['name'],
        "teacher_id" => (int)$data['teacher_id']
    ]);

} catch (Exception $e) {
    http_response_code(500);
    echo json_encode(["status" => "error", "message" => "Error en la base de datos: " . $e->getMessage()]);
}
?>