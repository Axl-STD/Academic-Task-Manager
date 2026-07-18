<?php
header('Content-Type: application/json');
require 'db.php';
$userId = $_GET['user_id'] ?? 0;

$sql = "SELECT DISTINCT u.id, u.username, u.full_name, u.profile_image 
        FROM users u
        JOIN section_members sm ON u.id = sm.student_id
        WHERE sm.section_id IN (SELECT section_id FROM section_members WHERE student_id = ?)
        AND u.id != ?"; // Excluimos al usuario que consulta

$stmt = $db->prepare($sql);
$stmt->execute([$userId, $userId]);
echo json_encode($stmt->fetchAll(PDO::FETCH_ASSOC));
?>