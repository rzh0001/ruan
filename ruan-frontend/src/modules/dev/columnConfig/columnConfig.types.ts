import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 寮€鍙戝伐鍏峰瓧娈甸厤缃疄浣撶被鍨?- 涓庡悗绔疍evColumnConfig瀹屽叏瀵瑰簲
 */
export interface DevColumnConfig extends BaseEntity {
  /** 涓婚敭ID */
  id: number
  /** 閰嶇疆ID */
  configId: number
  /** 鏁版嵁搴撳瓧娈靛悕 */
  columnName: string
  /** 鏁版嵁搴撳瓧娈电被鍨?*/
  columnType: string
  /** 瀛楁闀垮害 */
  columnLength?: number
  /** 鏄惁鍙负绌?*/
  isNullable: number
  /** 榛樿鍊?*/
  columnDefault?: string
  /** 瀛楁娉ㄩ噴 */
  columnComment?: string
  /** 鏄惁涓婚敭 */
  isPrimaryKey?: number
  /** Java瀛楁鍚?*/
  javaFieldName: string
  /** Java绫诲瀷 */
  javaType: string
  /** 瀛楁鏄剧ず鍚嶇О */
  fieldLabel: string
  /** 瀛楁鎻忚堪 */
  fieldDescription?: string
  /** 鎺掑簭 */
  sortOrder?: number
  /** 琛ㄥ崟绫诲瀷 */
  formType?: string
  /** 鏄惁蹇呭～ */
  isRequired?: number
  /** 鏄惁鍙 */
  isReadonly?: number
  /** 鍗犱綅绗?*/
  placeholder?: string
  /** 鏈€灏忛暱搴?*/
  minLength?: number
  /** 鏈€澶ч暱搴?*/
  maxLength?: number
  /** 鏈€灏忓€?*/
  minValue?: number
  /** 鏈€澶у€?*/
  maxValue?: number
  /** 姝ｅ垯琛ㄨ揪寮?*/
  regexPattern?: string
  /** 楠岃瘉澶辫触娑堟伅 */
  validationMessage?: string
  /** 鏄惁鏌ヨ瀛楁 */
  isQueryField?: number
  /** 鏌ヨ绫诲瀷 */
  queryType?: string
  /** 鏄惁鍦ㄥ垪琛ㄦ樉绀?*/
  isListShow?: number
  /** 鍒楄〃鍒楀搴?*/
  listWidth?: number
  /** 鏄惁鍙帓搴?*/
  isSortable?: number
  /** 鏁版嵁瀛楀吀缂栫爜 */
  dictCode?: string
  /** 鑷畾涔夐€夐」JSON */
  customOptions?: string
  /** 閫夐」鏁版嵁API鍦板潃 */
  optionsApiUrl?: string
  /** 閫夐」鏍囩瀛楁 */
  optionLabelField?: string
  /** 閫夐」鍊煎瓧娈?*/
  optionValueField?: string
}

/**
 * 寮€鍙戝伐鍏峰瓧娈甸厤缃垱寤篋TO
 */
export interface ColumnConfigCreateDto {
  /** 閰嶇疆ID */
  configId: number
  /** 鏁版嵁搴撳瓧娈靛悕 */
  columnName: string
  /** 鏁版嵁搴撳瓧娈电被鍨?*/
  columnType: string
  /** 瀛楁闀垮害 */
  columnLength?: number
  /** 鏄惁鍙负绌?*/
  isNullable: number
  /** 榛樿鍊?*/
  columnDefault?: string
  /** 瀛楁娉ㄩ噴 */
  columnComment?: string
  /** 鏄惁涓婚敭 */
  isPrimaryKey?: number
  /** Java瀛楁鍚?*/
  javaFieldName: string
  /** Java绫诲瀷 */
  javaType: string
  /** 瀛楁鏄剧ず鍚嶇О */
  fieldLabel: string
  /** 瀛楁鎻忚堪 */
  fieldDescription?: string
  /** 鎺掑簭 */
  sortOrder?: number
  /** 琛ㄥ崟绫诲瀷 */
  formType?: string
  /** 鏄惁蹇呭～ */
  isRequired?: number
  /** 鏄惁鍙 */
  isReadonly?: number
  /** 鍗犱綅绗?*/
  placeholder?: string
  /** 鏈€灏忛暱搴?*/
  minLength?: number
  /** 鏈€澶ч暱搴?*/
  maxLength?: number
  /** 鏈€灏忓€?*/
  minValue?: number
  /** 鏈€澶у€?*/
  maxValue?: number
  /** 姝ｅ垯琛ㄨ揪寮?*/
  regexPattern?: string
  /** 楠岃瘉澶辫触娑堟伅 */
  validationMessage?: string
  /** 鏄惁鏌ヨ瀛楁 */
  isQueryField?: number
  /** 鏌ヨ绫诲瀷 */
  queryType?: string
  /** 鏄惁鍦ㄥ垪琛ㄦ樉绀?*/
  isListShow?: number
  /** 鍒楄〃鍒楀搴?*/
  listWidth?: number
  /** 鏄惁鍙帓搴?*/
  isSortable?: number
  /** 鏁版嵁瀛楀吀缂栫爜 */
  dictCode?: string
  /** 鑷畾涔夐€夐」JSON */
  customOptions?: string
  /** 閫夐」鏁版嵁API鍦板潃 */
  optionsApiUrl?: string
  /** 閫夐」鏍囩瀛楁 */
  optionLabelField?: string
  /** 閫夐」鍊煎瓧娈?*/
  optionValueField?: string
}

/**
 * 寮€鍙戝伐鍏峰瓧娈甸厤缃洿鏂癉TO
 */
export interface ColumnConfigUpdateDto extends ColumnConfigCreateDto {
  /** ID */
  id: number
  
  /** 鐗堟湰鍙?*/
  version?: number
}

/**
 * 寮€鍙戝伐鍏峰瓧娈甸厤缃煡璇TO
 */
export interface ColumnConfigQueryDto extends BaseQuery {
  /** 閰嶇疆ID */
  configId?: number
  /** 鏁版嵁搴撳瓧娈靛悕 */
  columnName?: string
  /** 鏁版嵁搴撳瓧娈电被鍨?*/
  columnType?: string
  /** 瀛楁闀垮害 */
  columnLength?: number
  /** 鏄惁鍙负绌?*/
  isNullable?: number
  /** 榛樿鍊?*/
  columnDefault?: string
  /** 瀛楁娉ㄩ噴 */
  columnComment?: string
  /** 鏄惁涓婚敭 */
  isPrimaryKey?: number
  /** Java瀛楁鍚?*/
  javaFieldName?: string
  /** Java绫诲瀷 */
  javaType?: string
  /** 瀛楁鏄剧ず鍚嶇О */
  fieldLabel?: string
  /** 瀛楁鎻忚堪 */
  fieldDescription?: string
  /** 鎺掑簭 */
  sortOrder?: number
  /** 琛ㄥ崟绫诲瀷 */
  formType?: string
  /** 鏄惁蹇呭～ */
  isRequired?: number
  /** 鏄惁鍙 */
  isReadonly?: number
  /** 鍗犱綅绗?*/
  placeholder?: string
  /** 鏈€灏忛暱搴?*/
  minLength?: number
  /** 鏈€澶ч暱搴?*/
  maxLength?: number
  /** 鏈€灏忓€?*/
  minValue?: number
  /** 鏈€澶у€?*/
  maxValue?: number
  /** 姝ｅ垯琛ㄨ揪寮?*/
  regexPattern?: string
  /** 楠岃瘉澶辫触娑堟伅 */
  validationMessage?: string
  /** 鏄惁鏌ヨ瀛楁 */
  isQueryField?: number
  /** 鏌ヨ绫诲瀷 */
  queryType?: string
  /** 鏄惁鍦ㄥ垪琛ㄦ樉绀?*/
  isListShow?: number
  /** 鍒楄〃鍒楀搴?*/
  listWidth?: number
  /** 鏄惁鍙帓搴?*/
  isSortable?: number
  /** 鏁版嵁瀛楀吀缂栫爜 */
  dictCode?: string
  /** 鑷畾涔夐€夐」JSON */
  customOptions?: string
  /** 閫夐」鏁版嵁API鍦板潃 */
  optionsApiUrl?: string
  /** 閫夐」鏍囩瀛楁 */
  optionLabelField?: string
  /** 閫夐」鍊煎瓧娈?*/
  optionValueField?: string
}

/**
 * 寮€鍙戝伐鍏峰瓧娈甸厤缃鍥惧璞?
 */
export interface ColumnConfigVO extends DevColumnConfig {
  // 鍙互鍦ㄨ繖閲屾坊鍔犻澶栫殑鏄剧ず瀛楁
}

