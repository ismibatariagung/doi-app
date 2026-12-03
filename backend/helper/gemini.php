<?php
require_once __DIR__ . "/../config.php";
// File: public_html/api_doi/helper/gemini.php

function callGeminiAPI($base64Image, $prompt) {
    // API key diambil dari config.php
    $apiKey = GEMINI_API_KEY; // diatur di config.php 
    // ---------------------------------

    $url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" . $apiKey;

    $payload = [
        "contents" => [
            [
                "parts" => [
                    ["text" => $prompt],
                    [
                        "inline_data" => [
                            "mime_type" => "image/jpeg",
                            "data" => $base64Image
                        ]
                    ]
                ]
            ]
        ],
        "generationConfig" => [
            "response_mime_type" => "application/json"
        ]
    ];

    $ch = curl_init($url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($payload));
    curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/json']);
    
    $response = curl_exec($ch);
    
    if(curl_errno($ch)){
        return null;
    }
    curl_close($ch);

    // Parsing Response
    $json = json_decode($response, true);
    if (isset($json['candidates'][0]['content']['parts'][0]['text'])) {
        return json_decode($json['candidates'][0]['content']['parts'][0]['text'], true);
    }
    return null;
}
?>