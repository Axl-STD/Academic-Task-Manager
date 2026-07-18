<?php
header('Content-Type: application/json');
require 'db.php';

$json = json_decode(file_get_contents('php://input'), true);
$id = $json['id'];
$username = $json['username'];
$fullName = $json['full_name'];
$email = $json['email'];

$stmt = $db->prepare("UPDATE users SET username = ?, full_name = ?, email = ? WHERE id = ?");
if($stmt->execute([$username, $fullName, $email, $id])) {

    echo json_encode($json);
} else {
    http_response_code(500);
    echo json_encode(["error" => "Error al actualizar"]);
}
?>