# Notification Service (MS5)

Service Python 3.10+ avec FastAPI, enregistré dans Eureka. Les notifications et événements sont stockés en mémoire. Le port par défaut est 8085. La variable EUREKA_URL permet de remplacer l’adresse Eureka par défaut (http://localhost:8761/eureka).

## Démarrage sous Windows PowerShell

```powershell
cd Backend\notification-service
python -m pip install --user virtualenv
python -m virtualenv venv
.\venv\Scripts\activate
pip install -r requirements.txt
python main.py
```

Pour démarrer la seconde instance, ouvrez un autre terminal dans le même dossier avec le venv activé.

```powershell
$env:PORT="8095"
python main.py
```

- Documentation du service sur http://localhost:8085/swagger-ui.html
- Documentation centralisée sur http://localhost:8086/swagger-ui.html
