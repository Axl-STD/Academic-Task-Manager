<?php
header('Content-Type: application/json');
require 'db.php';
$teacherId = $_GET['user_id'] ?? 0;

$sql = "SELECT s.*, 
        COALESCE(
            (SELECT json_agg(json_build_object(
                'id', u.id, 
                'username', u.username, 
                'full_name', u.full_name,
                'profile_image', u.profile_image
            ))
            FROM section_members sm 
            JOIN users u ON sm.student_id = u.id 
            WHERE sm.section_id = s.id), '[]'
        ) as students
        FROM sections s 
        WHERE s.teacher_id = ?";

$stmt = $db->prepare($sql);
$stmt->execute([$teacherId]);
$sections = $stmt->fetchAll(PDO::FETCH_ASSOC);

foreach ($sections as &$s) {
    $s['students'] = json_decode($s['students']);
}

echo json_encode($sections);
?>