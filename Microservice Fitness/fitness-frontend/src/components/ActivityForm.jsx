import { Box, Button, duration, FormControl, InputLabel, MenuItem, Select, TextField } from '@mui/material'
import React, { act, useState } from 'react'
import { addActivity } from '../services/api';


const ActivityForm = ({onActivityAdded}) => {

    const [actvity,setActivity] = useState({
        type: "RUNNING",duration: '',caloriesBurned:'',
        additionalMetrics:{}
    });

    const handleSubmit = async (e) =>
    {
        e.preventDefault();
        try{
            await addActivity(actvity);
            onActivityAdded();
            setActivity({
                type: "RUNNING",duration: '',caloriesBurned:'',
                additionalMetrics:{}
            });
        } catch(error)
        {
            console.error(error);
        }
    }
  return (
    <Box component="form" sx={{ mb:2 }} onSubmit={handleSubmit}>
        <FormControl fullWidth sx={{mb :2}}>
  <InputLabel>Activity Type</InputLabel>
  <Select
    value={actvity.type}
    onChange={()=>{setActivity({...actvity, type:e.target.value})}}
  >
    <MenuItem value="RUNNING">Running</MenuItem>
    <MenuItem value="WALKING">Walking</MenuItem>
    <MenuItem value="CYCLING">Cycling</MenuItem>
  </Select>
</FormControl>
<TextField fullWidth
label= "Duration"
type='number'
sx={{mb:2}}
value={actvity.duration}
onChange={(e)=>{setActivity({...actvity, duration:e.target.value})}}
/>

<TextField fullWidth
label= "Calories Burned"
type='number'
sx={{mb:2}}
value={actvity.caloriesBurned}
onChange={(e)=>{setActivity({...actvity, caloriesBurned:e.target.value})}}
/>

<Button type='submit' variant='contained'>
    Add Activity
</Button>

    </Box>
  )
}

export default ActivityForm