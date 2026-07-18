<?php
header('Content-Type: application/json');
require 'db.php';

$userId = $_GET['user_id'] ?? 0;
$taskId = $_GET['id'] ?? 0;

// Subconsulta reutilizable para obtener los usuarios asignados como JSON
$assigned_users_sql = "COALESCE(
    (SELECT json_agg(json_build_object(
        'id', u.id,
        'username', u.username,
        'full_name', u.full_name,
        'email', u.email,
        'role', u.role,
        'profile_image', u.profile_image
    ))
    FROM task_members tm
    JOIN users u ON tm.user_id = u.id
    WHERE tm.task_id = t.id), '[]'
) as assigned_users";

// Nueva subconsulta para obtener los IDs de quienes ya completaron su parte
$completed_users_sql = "COALESCE(
    (SELECT json_agg(user_id) 
     FROM task_completions 
     WHERE task_id = t.id), '[]'
) as completed_by_users";

if ($taskId > 0) {
    // CASO 1: Detalle de una tarea específica
    $sql = "SELECT t.*, u_creator.username as creator_username, u_creator.profile_image as creator_image,
            $assigned_users_sql,
            $completed_users_sql
            FROM tasks t
            LEFT JOIN users u_creator ON t.creator_id = u_creator.id
            WHERE t.id = :tid";

    $stmt = $db->prepare($sql);
    $stmt->execute(['tid' => $taskId]);
    $task = $stmt->fetch(PDO::FETCH_ASSOC);

    if ($task) {
        // Decodificar los JSON de PostgreSQL para que PHP los envíe como arrays reales
        $task['assigned_users'] = json_decode($task['assigned_users']);
        $task['completed_by_users'] = json_decode($task['completed_by_users']);
        // Asegurar que is_group_task sea booleano para Android
        $task['is_group_task'] = (bool)$task['is_group_task'];
        
        echo json_encode($task);
    } else {
        http_response_code(404);
        echo json_encode(["status" => "error", "message" => "Tarea no encontrada"]);
    }

} else {
    // CASO 2: Lista de tareas del usuario (creadas por él o asignadas a él)
    $sql = "SELECT t.*, u_creator.username as creator_username, u_creator.profile_image as creator_image,
            $assigned_users_sql,
            $completed_users_sql
            FROM tasks t
            LEFT JOIN users u_creator ON t.creator_id = u_creator.id
            WHERE t.creator_id = :uid 
            OR EXISTS (SELECT 1 FROM task_members WHERE task_id = t.id AND user_id = :uid)
            ORDER BY t.created_at DESC";

    $stmt = $db->prepare($sql);
    $stmt->execute(['uid' => $userId]);
    $tasks = $stmt->fetchAll(PDO::FETCH_ASSOC);

    foreach ($tasks as &$task) {
        $task['assigned_users'] = json_decode($task['assigned_users']);
        $task['completed_by_users'] = json_decode($task['completed_by_users']);
        $task['is_group_task'] = (bool)$task['is_group_task'];
    }
    echo json_encode($tasks);
}
?>