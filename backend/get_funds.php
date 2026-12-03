<?php
include 'koneksi.php';
header('Content-Type: application/json');

$user_id = $_POST['user_id'];

$sql = "SELECT * FROM user_funds WHERE user_id = '$user_id'";
$result = mysqli_query($con, $sql);

$funds = array();
while($row = mysqli_fetch_assoc($result)) {
    $funds[] = $row;
}

echo json_encode([
    'success' => true,
    'data' => $funds
]);
?>