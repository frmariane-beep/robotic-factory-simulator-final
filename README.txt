Robotic Factory Simulator - CSC_4SL01
Exercises 1 to 4

Two Eclipse projects:
- fr.tp.inf112.projects.robotsim (simulator + persistence server)
- fr.tp.slr201.projects.robotsim.service.simulation (microservice)

Needed:
- Java 17 or newer
- Eclipse with Maven (Eclipse IDE for Java Developers or Enterprise Java)
- Kafka 3.8.1

Import:
1. Unzip to a short folder like C:\rfs (in Downloads, Windows gives "Path too long" on some jgrapht doc files).
2. Eclipse: File > Import > General > Existing Projects into Workspace, select the unzipped folder, tick both projects, Finish.
3. Right click the microservice project > Maven > Update Project > OK.

Run, in this order:
1. Zookeeper, then Kafka, in two terminals in the Kafka folder
2. fr.tp.inf112.projects.robotsim > src > fr.tp.inf112.projects.robotsim.persistence > PersistenceServer.java > Run As > Java Application (port 9091)
3. fr.tp.slr201.projects.robotsim.service.simulation > src/main/java > fr.tp.slr201.projects.robotsim.service.simulation > Application.java > Run As > Java Application (port 8082), wait for "Started Application"
4. fr.tp.inf112.projects.robotsim > config > SimulatorApplication.launch > Run As > SimulatorApplication


In the window:
1. File > Save Canvas (type a name) or File > Open Canvas (test1.factory ... test4.factory, puck-factory.factory). The model has to be saved or opened before Start, because the microservice reads it from the persistence server.
2. Animation > Start Animation (the first start of a new model takes 2-3 s).
3. Animation > Stop Animation.
