/* Import lang Files */
import french from '@/lang/french'

import { createI18n, type IntlDateTimeFormats, type IntlNumberFormats } from 'vue-i18n'
const i18n = createI18n({
  legacy: false,
  locale: 'fr',
  fallbackLocale: 'fr',
  messages: {
    fr: french.messages,
  },
  datetimeFormats: {
    fr: french.dateTimeFormats,
  } as IntlDateTimeFormats,
  numberFormats: {
    fr: french.numberFormats,
  } as IntlNumberFormats,
})
export default i18n
