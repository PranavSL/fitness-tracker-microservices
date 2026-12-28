export const MEAL_TYPES = { BREAKFAST: 'Breakfast', LUNCH: 'Lunch', DINNER: 'Dinner', SNACK: 'Snack' }

export const mealTypeForNow = () => {
  const hour = new Date().getHours()
  if (hour < 11) return 'BREAKFAST'
  if (hour < 16) return 'LUNCH'
  if (hour < 22) return 'DINNER'
  return 'SNACK'
}

export const grams = (value) => `${Math.round(value)} g`

const MAX_SIDE = 1280

// Photos from phones are several MB. Redrawing also removes metadata such as the GPS position.
export const shrinkPhoto = async (file) => {
  const image = await createImageBitmap(file)
  const scale = Math.min(1, MAX_SIDE / Math.max(image.width, image.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(image.width * scale)
  canvas.height = Math.round(image.height * scale)
  canvas.getContext('2d').drawImage(image, 0, 0, canvas.width, canvas.height)
  image.close()
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Photo could not be converted'))), 'image/jpeg', 0.85)
  })
}
