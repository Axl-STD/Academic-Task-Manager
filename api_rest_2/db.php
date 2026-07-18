<?php
$host = "localhost";
$port = "yourport";
$user = "user"; 
$dbname = "yourdbname"; 
$password = "yourpassword"; 

try {
    $db = new PDO("pgsql:host=$host;port=$port;dbname=$dbname", $user, $password);
    $db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
} catch (PDOException $e) {
   
    header('Content-Type: application/json');
    die(json_encode(["status" => "error", "message" => "Conexión fallida: " . $e->getMessage()]));
}
?>