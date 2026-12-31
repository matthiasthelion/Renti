/**
 * Khóa biểu tượng tiện ích (lưu ở house-service) → hình hiển thị.
 * Dùng emoji để không phải thêm thư viện icon; khóa lạ thì hiện nhãn mặc định.
 */
export const amenityIcons: Record<string, { emoji: string; label: string }> = {
  'air-conditioner': { emoji: '❄️', label: 'Máy lạnh' },
  'private-bathroom': { emoji: '🚿', label: 'Nhà tắm' },
  parking: { emoji: '🛵', label: 'Chỗ để xe' },
  wifi: { emoji: '🛜', label: 'Wi-Fi' },
  'water-heater': { emoji: '♨️', label: 'Nước nóng' },
  'free-hours': { emoji: '🕒', label: 'Giờ giấc' },
  fridge: { emoji: '🧊', label: 'Tủ lạnh' },
  'washing-machine': { emoji: '🧺', label: 'Máy giặt' },
  balcony: { emoji: '🌿', label: 'Ban công' },
  kitchen: { emoji: '🍳', label: 'Bếp' },
  elevator: { emoji: '🛗', label: 'Thang máy' },
  'security-camera': { emoji: '📹', label: 'Camera' },
  bed: { emoji: '🛏️', label: 'Giường' },
  wardrobe: { emoji: '🚪', label: 'Tủ quần áo' },
  tv: { emoji: '📺', label: 'Tivi' },
  pet: { emoji: '🐾', label: 'Thú cưng' },
  window: { emoji: '🪟', label: 'Cửa sổ' },
  mezzanine: { emoji: '🪜', label: 'Gác lửng' },
  gym: { emoji: '🏋️', label: 'Phòng gym' },
  pool: { emoji: '🏊', label: 'Hồ bơi' },
  'ev-charger': { emoji: '🔌', label: 'Sạc xe điện' },
  postbox: { emoji: '📮', label: 'Hòm thư/ Tủ bưu phẩm' },
  'fire-extinguisher': { emoji: '🧯', label: 'Phòng cháy - Chữa cháy' },
  'first-aid-kit': { emoji: '🩹', label: 'Hộp cứu thương' },

}

export const fallbackAmenityIcon = { emoji: '🏷️', label: 'Khác' }

/** Ô chọn biểu tượng trong form Admin */
export const amenityIconOptions = Object.entries(amenityIcons).map(([value, { emoji, label }]) => ({
  value,
  label: `${emoji}  ${label} (${value})`,
}))
