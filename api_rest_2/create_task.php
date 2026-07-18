<?php
header('Content-Type: application/json');
require 'db.php';

$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['title'], $data['creator_id'])) {
    echo json_encode(["status" => "error", "message" => "Datos incompletos"]);
    exit;
}

// Extraer nuevos campos o asignar nulos si no vienen
$due_date = !empty($data['due_date']) ? $data['due_date'] : null;
$reminder_date = !empty($data['reminder_date']) ? $data['reminder_date'] : null;
$reminder_time = !empty($data['reminder_time']) ? $data['reminder_time'] : null;
$reminder_frequency = $data['reminder_frequency'] ?? 'NONE';
// Convertir el booleano de Android a un formato que PostgreSQL entienda (true/false)
$is_group_task = isset($data['is_group_task']) && $data['is_group_task'] ? 'true' : 'false';

try {
    $db->beginTransaction();

    // 1. Insertar tarea con los nuevos campos
    $sql = "INSERT INTO tasks (
                title, 
                description, 
                status, 
                creator_id, 
                due_date, 
                reminder_date, 
                reminder_time, 
                reminder_frequency, 
                is_group_task
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::boolean) RETURNING id";

    $stmt = $db->prepare($sql);
    $stmt->execute([
        $data['title'], 
        $data['description'], 
        $data['status'] ?? 'PENDING', 
        $data['creator_id'],
        $due_date,
        $reminder_date,
        $reminder_time,
        $reminder_frequency,
        $is_group_task
    ]);
    
    $taskId = $stmt->fetchColumn();

    // 2. Insertar miembros asignados
    if (!empty($data['assigned_user_ids'])) {
        $stmtMember = $db->prepare("INSERT INTO task_members (task_id, user_id) VALUES (?, ?)");
        foreach ($data['assigned_user_ids'] as $uId) {
            $stmtMember->execute([$taskId, $uId]);
        }
    }

    $db->commit();
    
    // Devolvemos el objeto completo para que Android pueda programar el recordatorio con el ID real
    echo json_encode([
        "status" => "success", 
        "id" => (int)$taskId,
        "title" => $data['title'],
        "reminder_date" => $reminder_date,
        "reminder_time" => $reminder_time,
        "reminder_frequency" => $reminder_frequency
    ]);

} catch (Exception $e) {
    if ($db->inTransaction()) {
        $db->rollBack();
    }
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>