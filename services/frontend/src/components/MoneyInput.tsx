import { InputNumber, type InputNumberProps } from 'antd'

/** Ô nhập số tiền: hiện dấu chấm ngăn cách hàng nghìn ("3.500.000"), giá trị thật là số nguyên */
export function MoneyInput(props: InputNumberProps<number>) {
  return (
    <InputNumber<number>
      min={0}
      step={1000}
      style={{ width: '100%' }}
      formatter={(v) => (v == null ? '' : `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.'))}
      parser={(v) => Number((v ?? '').replace(/\D/g, '')) || 0}
      suffix="₫"
      {...props}
    />
  )
}