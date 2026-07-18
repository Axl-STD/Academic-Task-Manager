<?php
header('Content-Type: application/json');
require 'db.php';

$sectionId = $_GET['section_id'] ?? 0;
$studentIds = json_decode(file_get_contents("php://input"), true);

if ($sectionId <= 0 || !is_array($studentIds)) {
    echo json_encode(["status" => "error", "message" => "Datos inválidos"]);
    exit;
}

try {
    $db->beginTransaction();
    // Limpiamos miembros actuales para actualizar con la nueva lista
    $stmtDel = $db->prepare("DELETE FROM section_members WHERE section_id = ?");
    $stmtDel->execute([$sectionId]);

    if (!empty($studentIds)) {
        $stmtIns = $db->prepare("INSERT INTO section_members (section_id, student_id) VALUES (?, ?)");
        foreach ($studentIds as $sId) {
            $stmtIns->execute([$sectionId, $sId]);
        }
    }
    $db->commit();
    echo json_encode(["status" => "success"]);
} catch (Exception $e) {
    $db->rollBack();
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>