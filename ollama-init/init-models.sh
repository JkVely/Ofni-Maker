#!/bin/sh
# init-models.sh — se ejecuta al arrancar el contenedor de Ollama
# Baja los modelos que OFNI necesita para que estén listos sin intervención manual.

set -e

MODELS="gemma4:e4b qwen2.5vl:3b"

echo "==> Iniciando Ollama en segundo plano..."
ollama serve &
OLLAMA_PID=$!

echo "==> Esperando a que Ollama responda..."
for i in $(seq 1 30); do
  if curl -s http://localhost:11434/api/tags >/dev/null 2>&1; then
    echo "==> Ollama está listo."
    break
  fi
  sleep 2
done

echo "==> Descargando modelos de IA (puede tardar varios minutos)..."
for model in $MODELS; do
  echo "    -> $model"
  ollama pull "$model"
done

echo "==> Modelos instalados:"
ollama list

# Mantener el contenedor vivo
wait $OLLAMA_PID
