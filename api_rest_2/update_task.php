<?php
header('Content-Type: application/json');
require 'db.php';

$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['id'])) {
    echo json_encode(["status" => "error", "message" => "ID no proporcionado"]);
    exit;
}

// Extraer nuevos campos
$due_date = !empty($data['due_date']) ? $data['due_date'] : null;
$reminder_date = !empty($data['reminder_date']) ? $data['reminder_date'] : null;
$reminder_time = !empty($data['reminder_time']) ? $data['reminder_time'] : null;
$reminder_frequency = $data['reminder_frequency'] ?? 'NONE';
$is_group_task = isset($data['is_group_task']) && $data['is_group_task'] ? 'true' : 'false';

try {
    $db->beginTransaction();

    // 1. Actualizar la tarea principal
    $sql = "UPDATE tasks SET 
                title = ?, 
                description = ?, 
                status = ?, 
                due_date = ?, 
                reminder_date = ?, 
                reminder_time = ?, 
                reminder_frequency = ?, 
                is_group_task = ?::boolean 
            WHERE id = ?";

    $stmt = $db->prepare($sql);
    $stmt->execute([
        $data['title'], 
        $data['description'], 
        $data['status'],
        $due_date,
        $reminder_date,
        $reminder_time,
        $reminder_frequency,
        $is_group_task,
        $data['id']
    ]);

    // 2. Actualizar miembros (Borrar anteriores y reinsertar los nuevos)
    if (isset($data['assigned_user_ids'])) {
        $stmtDelete = $db->prepare("DELETE FROM task_members WHERE task_id = ?");
        $stmtDelete->execute([$data['id']]);

        if (!empty($data['assigned_user_ids'])) {
            $stmtInsert = $db->prepare("INSERT INTO task_members (task_id, user_id) VALUES (?, ?)");
            foreach ($data['assigned_user_ids'] as $uId) {
                $stmtInsert->execute([$data['id'], $uId]);
            }
        }
    }

    $db->commit();
    echo json_encode(["status" => "success"]);
} catch (Exception $e) {
    if ($db->inTransaction()) $db->rollBack();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>