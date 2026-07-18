<?php
header('Content-Type: application/json');
require 'db.php';

$userId = $_POST['user_id'];
$targetDir = "uploads/profiles/";

// Crear carpeta si no existeif (!file_exists($targetDir)) {
if (!is_dir($targetDir)) {
    mkdir($targetDir, 0777, true);
}

if ($_FILES['image']) {
    $fileName = "user_" . $userId . "_" . time() . ".jpg";
    $targetFile = $targetDir . $fileName;

    if (move_uploaded_file($_FILES['image']['tmp_name'], $targetFile)) {
        // Guardar la ruta relativa en la DB
        $dbPath = "uploads/profiles/" . $fileName;
        $stmt = $db->prepare("UPDATE users SET profile_image = ? WHERE id = ?");
        $stmt->execute([$dbPath, $userId]);

        // Devolver el usuario actualizado
        $stmtUser = $db->prepare("SELECT * FROM users WHERE id = ?");
        $stmtUser->execute([$userId]);
        $user = $stmtUser->fetch(PDO::FETCH_ASSOC);
        
        echo json_encode($user);
    } else {
        echo json_encode(["status" => "error", "message" => "Error al mover archivo"]);
    }
} else {
    echo json_encode(["status" => "error", "message" => "No se recibió imagen"]);
}
?>