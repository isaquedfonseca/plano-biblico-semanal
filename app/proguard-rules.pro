# Manter Worker do WorkManager (instanciado via reflexão)
-keep class com.leiturabiblica.jw.notifications.ReminderWorker { *; }

# Manter entidades e DAOs do Room
-keep class com.leiturabiblica.jw.data.db.** { *; }

# Preservar nomes de ficheiros e linhas para relatórios de falhas no Play Console
-keepattributes SourceFile,LineNumberTable
