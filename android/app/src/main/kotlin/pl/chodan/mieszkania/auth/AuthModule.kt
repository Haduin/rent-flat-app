package pl.chodan.mieszkania.auth

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: KeycloakAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindTokenStore(impl: AuthStateStore): TokenStore
}
