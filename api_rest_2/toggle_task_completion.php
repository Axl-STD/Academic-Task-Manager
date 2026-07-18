<?php
// toggle_task_completion.php
header('Content-Type: application/json');
require 'db.php';

$taskId = $_GET['task_id'] ?? 0;
$userId = $_GET['user_id'] ?? 0;

if (!$taskId || !$userId) {
    echo json_encode(["status" => "error", "message" => "Faltan parámetros"]);
    exit;
}

try {
    $db->beginTransaction();

    // 1. Ver si ya marcó como completado para alternar (toggle)
    $check = $db->prepare("SELECT 1 FROM task_completions WHERE task_id = ? AND user_id = ?");
    $check->execute([$taskId, $userId]);
    
    if ($check->fetch()) {
        $stmt = $db->prepare("DELETE FROM task_completions WHERE task_id = ? AND user_id = ?");
        $stmt->execute([$taskId, $userId]);
    } else {
        $stmt = $db->prepare("INSERT INTO task_completions (task_id, user_id) VALUES (?, ?)");
        $stmt->execute([$taskId, $userId]);
    }

    // --- LÓGICA DE AUTO-COMPLETADO ---

    // 2. Contar cuántos usuarios están asignados a la tarea
    $stmtCount = $db->prepare("SELECT COUNT(*) FROM task_members WHERE task_id = ?");
    $stmtCount->execute([$taskId]);
    $assignedCount = $stmtCount->fetchColumn();
    
    // El total de participantes es: usuarios asignados + 1 (el creador)
    $totalParticipants = $assignedCount + 1;

    // 3. Contar cuántos ya marcaron como completado en task_completions
    $stmtDone = $db->prepare("SELECT COUNT(*) FROM task_completions WHERE task_id = ?");
    $stmtDone->execute([$taskId]);
    $totalCompleted = $stmtDone->fetchColumn();

    // 4. Actualizar el estado global de la tarea
    if ($totalCompleted >= $totalParticipants) {
        // Todos terminaron -> Marcar como COMPLETED
        $stmtUpdate = $db->prepare("UPDATE tasks SET status = 'COMPLETED' WHERE id = ?");
        $stmtUpdate->execute([$taskId]);
    } else {
        // Si alguien desmarcó, y estaba en COMPLETED, regresarla a IN_PROGRESS
        $stmtUpdate = $db->prepare("UPDATE tasks SET status = 'IN_PROGRESS' WHERE id = ? AND status = 'COMPLETED'");
        $stmtUpdate->execute([$taskId]);
    }

    $db->commit();
    echo json_encode(["status" => "success"]);

} catch (Exception $e) {
    if ($db->inTransaction()) $db->rollBack();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>