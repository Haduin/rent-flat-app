package pl.chodan.mieszkania.templates

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ExpenseTemplatesApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

@Module
@InstallIn(SingletonComponent::class)
object TemplatesModule {

    @Provides
    fun provideLoadTemplates(api: ExpenseTemplatesApi): LoadTemplates = LoadTemplates {
        apiCall { api.getExpenseTemplates() }.map { it.toTemplateItems() }
    }

    @Provides
    fun provideCreateTemplate(api: ExpenseTemplatesApi): CreateTemplate = CreateTemplate { values ->
        apiCall { api.createExpenseTemplate(values.toAddRequest()) }.map {}
    }

    @Provides
    fun provideUpdateTemplate(api: ExpenseTemplatesApi): UpdateTemplate = UpdateTemplate { templateId, values ->
        apiCall { api.updateExpenseTemplate(templateId, values.toUpdateRequest()) }
    }

    @Provides
    fun provideDisableTemplate(api: ExpenseTemplatesApi): DisableTemplate = DisableTemplate { templateId ->
        apiCall { api.deleteExpenseTemplate(templateId) }
    }
}
