package com.example.ironflow.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.ironflow.core.data.AndroidExerciseNameResolver
import com.example.ironflow.core.data.DefaultExerciseRepository
import com.example.ironflow.core.data.DefaultRoutineRepository
import com.example.ironflow.core.data.DefaultRoutineShareRepository
import com.example.ironflow.core.data.DefaultWorkoutRepository
import com.example.ironflow.core.data.ExerciseNameResolver
import com.example.ironflow.core.data.ExerciseRepository
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.data.RoutineShareRepository
import com.example.ironflow.core.data.WorkoutRepository
import com.example.ironflow.core.database.IronFlowDatabase
import com.example.ironflow.core.database.Migrations
import com.example.ironflow.core.database.dao.ExerciseDao
import com.example.ironflow.core.database.dao.RoutineDao
import com.example.ironflow.core.database.dao.WorkoutDao
import com.example.ironflow.core.datastore.DefaultUserPreferencesRepository
import com.example.ironflow.core.datastore.UserPreferencesRepository
import com.example.ironflow.core.util.SystemTimeProvider
import com.example.ironflow.core.util.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
  @Provides
  @Singleton
  fun database(@ApplicationContext context: Context): IronFlowDatabase =
    // Sem fallbackToDestructiveMigration: perder dados do usuário é proibido (CLAUDE.md §5).
    Room.databaseBuilder(context, IronFlowDatabase::class.java, IronFlowDatabase.NAME)
      .addMigrations(*Migrations.ALL)
      .build()

  @Provides fun exerciseDao(database: IronFlowDatabase): ExerciseDao = database.exerciseDao()

  @Provides fun routineDao(database: IronFlowDatabase): RoutineDao = database.routineDao()

  @Provides fun workoutDao(database: IronFlowDatabase): WorkoutDao = database.workoutDao()

  @Provides
  @Singleton
  fun preferencesDataStore(
    @ApplicationContext context: Context,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
  ): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(scope = CoroutineScope(ioDispatcher + SupervisorJob())) {
      context.preferencesDataStoreFile("user_preferences")
    }

  @Provides fun timeProvider(): TimeProvider = SystemTimeProvider
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
  @Binds
  abstract fun exerciseRepository(impl: DefaultExerciseRepository): ExerciseRepository

  @Binds abstract fun routineRepository(impl: DefaultRoutineRepository): RoutineRepository

  @Binds
  abstract fun routineShareRepository(impl: DefaultRoutineShareRepository): RoutineShareRepository

  @Binds abstract fun workoutRepository(impl: DefaultWorkoutRepository): WorkoutRepository

  @Binds
  abstract fun userPreferencesRepository(
    impl: DefaultUserPreferencesRepository
  ): UserPreferencesRepository

  @Binds
  abstract fun exerciseNameResolver(impl: AndroidExerciseNameResolver): ExerciseNameResolver
}
