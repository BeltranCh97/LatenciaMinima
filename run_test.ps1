param(
    [Parameter(Mandatory=$false)]
    [int]$Requests = 1000
)

Write-Host "Compilando código Java..." -ForegroundColor Cyan
javac src/LatencyServer.java src/LatencyClient.java
if ($LASTEXITCODE -ne 0) {
    Write-Host "Error en la compilación" -ForegroundColor Red
    exit 1
}

Write-Host "Iniciando el servidor en segundo plano..." -ForegroundColor Cyan
# Start the server as a background job
$serverProcess = Start-Process java -ArgumentList "-cp", "src", "LatencyServer" -WindowStyle Hidden -PassThru

# Give the server a moment to start
Start-Sleep -Seconds 2

Write-Host "Ejecutando el cliente con $Requests peticiones..." -ForegroundColor Cyan
java -cp src LatencyClient $Requests | Tee-Object -FilePath "resultados.log"

Write-Host "Deteniendo el servidor..." -ForegroundColor Cyan
Stop-Process -Id $serverProcess.Id -Force
Write-Host "Prueba finalizada. Los resultados han sido guardados en resultados.log" -ForegroundColor Green
