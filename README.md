Questo progetto nasce per mostrare una possibile soluzione alla creazione di un sistema di form con back-end esterno alla piattaforma AEM (adobe experinece manager on premis o cloud)

per creare il progetto è statato usato questo comando

mvn -B archetype:generate -D archetypeGroupId=com.adobe.aem -D archetypeArtifactId=aem-project-archetype -D archetypeVersion=56 -D appTitle="Demo Form Adativi" -D appId="myNMsite" -D groupId="com.myNMsite" -D aemVersion=cloud

l'implementazione verterà su un backend che dovra ricevre i dati e fornira anche uno schema dei dati che si aspetta in input 
in questo test useremo una servlet che farà da midleware per proteggere l'endpoint a backend 

### comportamento attesso dal back-end
-fornire uno schema della servlet
-validazione dei campi

### comportamento attesso da AEM
- lettura dello schema
- creazione della form
- gestione invio servlet e validazione dati pre invio al backend 

### Must
- proveremo a creare una comunicazione aem back-end in mutual
- proveremo a scrivere direttamente su un DB (Postgresso o MySQL) usando AEM
