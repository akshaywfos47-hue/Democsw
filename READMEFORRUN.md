start csw services before running any component

* csw-services start 

set interface name i choole lo 

* export INTERFACE_NAME=lo

update alaram to configuratin file when u create new file or after modification on alaram file 

* csw-alarm-cli init csw-sampleassembly/src/main/resources/streamalaram.conf --local

to start democsw project run this command 

* sbt "csw-sampledeploy/runMain csw.sampledeploy.SampleContainerCmdApp --local ./src/main/resources/SampleContainer1.conf"

