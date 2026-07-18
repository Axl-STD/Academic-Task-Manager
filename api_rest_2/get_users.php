<?php
header('Content-Type: application/json');
require 'db.php';
// AGREGAMOS 'profile_image' AQUÍ:
$stmt = $db->query("SELECT id, username, full_name, email, role, profile_image FROM users");
echo json_encode($stmt->fetchAll(PDO::FETCH_ASSOC));
?>