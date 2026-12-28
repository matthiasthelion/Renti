import type { IdDocumentType } from '@/types/domain'

interface IdDocumentRule {
  label: string
  /** Kiểm tra sau khi đã bỏ khoảng trắng và viết hoa, giống IdDocuments.normalize ở identity-service */
  pattern: RegExp
  message: string
  placeholder: string
  /** true: người dùng chọn quốc gia cấp; false: giấy tờ Việt Nam, backend tự gán VN */
  needsCountry: boolean
}

/** Phải khớp với enum IdDocumentType của identity-service */
export const idDocumentRules: Record<IdDocumentType, IdDocumentRule> = {
  VN_CITIZEN_ID: {
    label: 'Căn cước công dân Việt Nam',
    pattern: /^\d{12}$/,
    message: 'Số Căn cước và Căn cước công dân Việt Nam phải gồm 12 chữ số',
    placeholder: '001234567890',
    needsCountry: false,
  },
  VN_DRIVING_LICENSE_PET: {
    label: 'Giấy phép lái xe Việt Nam (thẻ PET)',
    pattern: /^\d{12}$/,
    message: 'Số giấy phép lái xe thẻ PET phải gồm 12 chữ số',
    placeholder: '12 chữ số in màu đỏ ở mặt trước, không phải số phôi',
    needsCountry: false,
  },
  VN_DRIVING_LICENSE_PAPER: {
    label: 'Giấy phép lái xe Việt Nam (bìa giấy)',
    pattern: /^[A-Z0-9]{6,15}$/,
    message: 'Số giấy phép lái xe bìa giấy gồm 6 đến 15 chữ cái hoặc chữ số',
    placeholder: 'Số giấy phép ở mặt trước',
    needsCountry: false,
  },
  VN_PASSPORT: {
    label: 'Hộ chiếu Việt Nam',
    pattern: /^[A-Z]\d{7}$/,
    message: 'Số hộ chiếu Việt Nam gồm 1 chữ cái và 7 chữ số, ví dụ C1234567',
    placeholder: 'C1234567',
    needsCountry: false,
  },
  INTERNATIONAL_DRIVING_PERMIT: {
    label: 'Giấy phép lái xe quốc tế',
    pattern: /^[A-Z0-9-]{5,20}$/,
    message: 'Số giấy phép lái xe quốc tế gồm 5 đến 20 chữ cái, chữ số hoặc dấu gạch ngang',
    placeholder: 'Số in trên giấy phép',
    needsCountry: true,
  },
  FOREIGN_PASSPORT: {
    label: 'Hộ chiếu nước ngoài',
    pattern: /^[A-Z0-9]{5,20}$/,
    message: 'Số hộ chiếu gồm 5 đến 20 chữ cái hoặc chữ số',
    placeholder: 'Số in trên trang thông tin',
    needsCountry: true,
  },
}

export const idDocumentTypeOptions = (Object.keys(idDocumentRules) as IdDocumentType[]).map((value) => ({
  value,
  label: idDocumentRules[value].label,
}))

export const normalizeIdDocumentNumber = (value: string) => value.replace(/\s+/g, '').toUpperCase()

// Mã quốc gia ISO 3166-1 alpha-2, đúng danh sách Locale.getISOCountries() mà backend dùng để kiểm tra
const ISO_COUNTRY_CODES = 'AD AE AF AG AI AL AM AO AQ AR AS AT AU AW AX AZ BA BB BD BE BF BG BH BI BJ BL BM BN BO BQ BR BS BT BV BW BY BZ CA CC CD CF CG CH CI CK CL CM CN CO CR CU CV CW CX CY CZ DE DJ DK DM DO DZ EC EE EG EH ER ES ET FI FJ FK FM FO FR GA GB GD GE GF GG GH GI GL GM GN GP GQ GR GS GT GU GW GY HK HM HN HR HT HU ID IE IL IM IN IO IQ IR IS IT JE JM JO JP KE KG KH KI KM KN KP KR KW KY KZ LA LB LC LI LK LR LS LT LU LV LY MA MC MD ME MF MG MH MK ML MM MN MO MP MQ MR MS MT MU MV MW MX MY MZ NA NC NE NF NG NI NL NO NP NR NU NZ OM PA PE PF PG PH PK PL PM PN PR PS PT PW PY QA RE RO RS RU RW SA SB SC SD SE SG SH SI SJ SK SL SM SN SO SR SS ST SV SX SY SZ TC TD TF TG TH TJ TK TL TM TN TO TR TT TV TW TZ UA UG UM US UY UZ VA VC VE VG VI VN VU WF WS YE YT ZA ZM ZW'.split(' ')

const regionNames = new Intl.DisplayNames(['vi'], { type: 'region' })

/** Danh sách quốc gia cho ô chọn, tên tiếng Việt, sắp theo bảng chữ cái tiếng Việt */
export const countryOptions = ISO_COUNTRY_CODES.map((code) => ({
  value: code,
  label: `${regionNames.of(code) ?? code} (${code})`,
})).sort((a, b) => a.label.localeCompare(b.label, 'vi'))

export const countryName = (code?: string) => (code ? (regionNames.of(code) ?? code) : '')