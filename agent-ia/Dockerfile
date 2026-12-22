FROM python:3.13-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
USER 1000
EXPOSE 8000
# Délai long : un petit modèle sur processeur peut mettre plusieurs minutes.
CMD ["gunicorn", "--bind", "0.0.0.0:8000", "--threads", "4", "--timeout", "900", "app:app"]
